package internal.common.web;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * Registers {@link HttpRequestLoggingFilter} on all paths with highest precedence.
 */
@Configuration
public class HttpRequestLoggingConfig {

    @Bean
    public FilterRegistrationBean<HttpRequestLoggingFilter> httpRequestLoggingFilterRegistration() {
        FilterRegistrationBean<HttpRequestLoggingFilter> reg =
                new FilterRegistrationBean<>(new HttpRequestLoggingFilter());
        reg.setOrder(Ordered.HIGHEST_PRECEDENCE);
        reg.addUrlPatterns("/*");
        reg.setName("httpRequestLoggingFilter");
        return reg;
    }
}
