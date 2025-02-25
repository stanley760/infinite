package io.adana.infinite.framework.web.config.gzip;

import io.adana.infinite.framework.web.filters.GzipFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;

/**
 * @author sakura
 * @description: gzip's configuration
 * @datetime 2022-12-01 15:09
 * @version: 1.0
 */
@AutoConfiguration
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
