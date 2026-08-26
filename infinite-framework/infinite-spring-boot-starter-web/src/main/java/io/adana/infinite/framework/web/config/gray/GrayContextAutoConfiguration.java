package io.adana.infinite.framework.web.config.gray;

import io.adana.infinite.framework.common.domain.enums.WebFilterOrderEnum;
import io.adana.infinite.framework.web.filters.GrayContextWebFilter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;

/**
 * 灰度上下文自动装配（紧随租户过滤器之后执行）
 *
 * @author stanley
 */
@AutoConfiguration
public class GrayContextAutoConfiguration {

    @Bean
    public FilterRegistrationBean<GrayContextWebFilter> grayContextWebFilter() {
        FilterRegistrationBean<GrayContextWebFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new GrayContextWebFilter());
        registration.setOrder(WebFilterOrderEnum.TENANT_CONTEXT_FILTER + 1);
        return registration;
    }
}
