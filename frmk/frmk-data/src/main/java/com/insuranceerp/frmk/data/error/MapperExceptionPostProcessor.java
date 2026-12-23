package com.insuranceerp.frmk.data.error;

import com.insuranceerp.frmk.data.mapper.BaseMapper;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.apache.ibatis.binding.MapperProxy;
import org.apache.ibatis.mapping.SqlCommandType;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;

/**
 * 모든 MyBatis Mapper 빈을 감싸, 호출에서 난 DB 예외를 {@link DbExceptionTranslator}로 바꾼다.
 *
 * <p>{@code @Mapper}·{@code @MapperScan} 어느 쪽으로 등록했든, MyBatis가 만든 Mapper 프록시면 감싼다. 변환을 Mapper에서 하므로
 * HTTP 요청·배치·이벤트 수신 어디서 호출해도 같은 에러 코드가 나온다.
 */
public class MapperExceptionPostProcessor implements BeanPostProcessor {

    private final ObjectProvider<SqlSessionFactory> sqlSessionFactory;

    public MapperExceptionPostProcessor(ObjectProvider<SqlSessionFactory> sqlSessionFactory) {
        this.sqlSessionFactory = sqlSessionFactory;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        if (!Proxy.isProxyClass(bean.getClass()) || !(Proxy.getInvocationHandler(bean) instanceof MapperProxy<?>)) {
            return bean;
        }
        // MyBatis는 Mapper 인터페이스 하나로 프록시를 만든다
        Class<?> mapperInterface = bean.getClass().getInterfaces()[0];
        ProxyFactory factory = new ProxyFactory(bean);
        factory.addAdvice(new TranslatingInterceptor(mapperInterface, sqlSessionFactory));
        return factory.getProxy(mapperInterface.getClassLoader());
    }

    private record TranslatingInterceptor(Class<?> mapperInterface, ObjectProvider<SqlSessionFactory> sqlSessionFactory)
            implements MethodInterceptor {

        @Override
        public Object invoke(MethodInvocation invocation) throws Throwable {
            try {
                return invocation.proceed();
            } catch (RuntimeException ex) {
                throw DbExceptionTranslator.translate(ex, () -> commandType(invocation.getMethod()));
            }
        }

        /** MyBatis와 같은 순서로 statement를 찾는다: Mapper 인터페이스 이름, 없으면 메서드를 선언한 인터페이스 이름 */
        private SqlCommandType commandType(Method method) {
            SqlSessionFactory factory = sqlSessionFactory.getIfUnique();
            if (factory == null) {
                return SqlCommandType.UNKNOWN;
            }
            Configuration configuration = factory.getConfiguration();
            for (Class<?> owner : new Class<?>[] {mapperInterface, method.getDeclaringClass()}) {
                String id = owner.getName() + "." + method.getName();
                if (configuration.hasStatement(id, false)) {
                    return configuration.getMappedStatement(id, false).getSqlCommandType();
                }
            }
            return listCommandType(method);
        }

        /** BaseMapper의 다건 default 메서드는 statement가 없다. 안에서 부르는 단건 SQL의 종류로 본다 */
        private static SqlCommandType listCommandType(Method method) {
            if (method.getDeclaringClass() != BaseMapper.class) {
                return SqlCommandType.UNKNOWN;
            }
            return switch (method.getName()) {
                case "insertList" -> SqlCommandType.INSERT;
                case "updateList" -> SqlCommandType.UPDATE;
                case "deleteList" -> SqlCommandType.DELETE;
                default -> SqlCommandType.UNKNOWN;
            };
        }
    }
}
