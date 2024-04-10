package io.adana.infinite.framework.web.config;

import io.adana.infinite.framework.web.filters.GzipFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @author sakura
 * @description: gzip's configuration
 * @datetime 2022-12-01 15:09
 * @version: 1.0
 */
@Configuration
@RequiredArgsConstructor
public class GzipConfig {

    private final GzipFilter gzipFilter;

    @Bean
    public FilterRegistrationBean<GzipFilter> gzipFilterFilterRegistrationBean() {
        FilterRegistrationBean<GzipFilter> registrationBean = new FilterRegistrationBean<>();
        registrationBean.setFilter(gzipFilter);
        registrationBean.setName("gzipFilter");
        registrationBean.addUrlPatterns("/*");
        registrationBean.setOrder(1);
        return registrationBean;
    }
}
