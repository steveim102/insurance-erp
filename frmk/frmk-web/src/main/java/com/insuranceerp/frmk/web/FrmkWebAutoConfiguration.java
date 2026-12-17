package com.insuranceerp.frmk.web;

import com.insuranceerp.frmk.web.error.GlobalExceptionHandler;
import com.insuranceerp.frmk.web.json.BigDecimalAsStringSerializer;
import com.insuranceerp.frmk.web.user.RequestUserIdPostProcessor;
import com.insuranceerp.frmk.web.user.UserContextFilter;
import io.micrometer.tracing.Tracer;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.webmvc.autoconfigure.WebMvcAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.FixedLocaleResolver;
import tools.jackson.databind.module.SimpleModule;

/**
 * frmk-web 자동 설정. 서비스는 frmk-web 의존성만 넣으면 된다 (ADR 0007 §5).
 *
 * <ul>
 *   <li>공통 예외 처리기 (api.md §1.2)
 *   <li>사용자 컨텍스트와 {@code requestUserId} 덮어쓰기 (api.md §1.5)
 *   <li>금액 JSON 문자열 (api.md §1.4)
 *   <li>한국어 고정 로케일: 검증 메시지가 요청 언어·서버 언어와 상관없이 한국어로 나온다
 * </ul>
 *
 * <p>traceId는 Spring Boot의 Micrometer Tracing 자동 설정이 만든다. 여기서는 응답에 담기만 한다.
 */
@AutoConfiguration(before = WebMvcAutoConfiguration.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class FrmkWebAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public GlobalExceptionHandler globalExceptionHandler(ObjectProvider<Tracer> tracer) {
        return new GlobalExceptionHandler(tracer);
    }

    @Bean
    public FilterRegistrationBean<UserContextFilter> userContextFilter() {
        FilterRegistrationBean<UserContextFilter> registration = new FilterRegistrationBean<>(new UserContextFilter());
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 100);
        return registration;
    }

    @Bean
    public static RequestUserIdPostProcessor requestUserIdPostProcessor() {
        return new RequestUserIdPostProcessor();
    }

    @Bean
    public JsonMapperBuilderCustomizer bigDecimalAsStringCustomizer() {
        return builder -> builder.addModule(new SimpleModule("frmk-bigdecimal")
                .addSerializer(BigDecimal.class, new BigDecimalAsStringSerializer()));
    }

    /** Spring MVC가 이름으로 찾는 빈이라 이름을 {@code localeResolver}로 둔다. */
    @Bean(name = "localeResolver")
    @ConditionalOnMissingBean(name = "localeResolver")
    public LocaleResolver localeResolver() {
        return new FixedLocaleResolver(Locale.KOREA);
    }
}
