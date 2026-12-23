package com.insuranceerp.frmk.data;

import com.insuranceerp.frmk.data.audit.AuditInterceptor;
import com.insuranceerp.frmk.data.error.MapperExceptionPostProcessor;
import java.time.Clock;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.boot.autoconfigure.MybatisAutoConfiguration;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * frmk-data 자동 설정. 서비스는 frmk-data 의존성만 넣으면 된다 (ADR 0007 §5).
 *
 * <ul>
 *   <li>MyBatis 공통 설정 ({@link MybatisDefaults})
 *   <li>감사 컬럼 자동 채우기 ({@link AuditInterceptor})
 *   <li>DB 제약 위반 → {@code DUPLICATED}·{@code DATA_IN_USE} 변환 (api.md §1.2)
 * </ul>
 *
 * <p>MyBatis 자동 설정이 {@code Interceptor}·{@code ConfigurationCustomizer} 빈을 모아 쓰므로 그보다 먼저 등록한다.
 */
@AutoConfiguration(before = MybatisAutoConfiguration.class)
@ConditionalOnClass(SqlSessionFactory.class)
public class FrmkDataAutoConfiguration {

    /** 감사 일시의 기준 시계. 테스트에서는 고정 시계 빈으로 바꾼다 */
    @Bean
    @ConditionalOnMissingBean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public MybatisDefaults mybatisDefaults() {
        return new MybatisDefaults();
    }

    @Bean
    public AuditInterceptor auditInterceptor(Clock clock) {
        return new AuditInterceptor(clock);
    }

    @Bean
    public static MapperExceptionPostProcessor mapperExceptionPostProcessor(
            ObjectProvider<SqlSessionFactory> sqlSessionFactory) {
        return new MapperExceptionPostProcessor(sqlSessionFactory);
    }
}
