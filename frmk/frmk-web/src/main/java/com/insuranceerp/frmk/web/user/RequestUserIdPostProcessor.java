package com.insuranceerp.frmk.web.user;

import java.util.List;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;

/**
 * Spring MVC의 인자 resolver를 모두 {@link RequestUserIdResolver}로 감싼다.
 *
 * <p>{@code @RequestBody}와 {@code @ModelAttribute}는 서로 다른 resolver가 만들고, 기본 resolver 목록은 adapter가 초기화될 때
 * 정해진다. 그래서 초기화가 끝난 adapter의 목록을 감싼 목록으로 바꾼다.
 */
public class RequestUserIdPostProcessor implements BeanPostProcessor {

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        if (bean instanceof RequestMappingHandlerAdapter adapter) {
            List<HandlerMethodArgumentResolver> resolvers = adapter.getArgumentResolvers();
            if (resolvers != null) {
                adapter.setArgumentResolvers(resolvers.stream()
                        .<HandlerMethodArgumentResolver>map(RequestUserIdResolver::new)
                        .toList());
            }
        }
        return bean;
    }
}
