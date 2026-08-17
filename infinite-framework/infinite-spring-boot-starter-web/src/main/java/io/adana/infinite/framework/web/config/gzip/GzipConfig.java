package io.adana.infinite.framework.web.config.gzip;

import io.adana.infinite.framework.common.domain.enums.WebFilterOrderEnum;
import io.adana.infinite.framework.web.filters.GzipFilter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;

/**
 * gzip's configuration
 *
 * <p>通过 SPI（{@code
 * META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports}） 加载，而非依赖 {@link
 * io.adana.infinite.framework.web.config.WebMvcConfig} 的 ComponentScan， 以避免
 * {@code @AutoConfiguration} 类被组件扫描后其排序语义失效。
 *
 * @author sakura
 * @date 2022-12-01 15:09
 * @version 1.0
 */
@AutoConfiguration
public class GzipConfig {

    @Bean
    public GzipFilter gzipFilter() {
        return new GzipFilter();
    }

    @Bean
    public FilterRegistrationBean<GzipFilter> gzipFilterFilterRegistrationBean(
            GzipFilter gzipFilter) {
        FilterRegistrationBean<GzipFilter> registrationBean = new FilterRegistrationBean<>();
        registrationBean.setFilter(gzipFilter);
        registrationBean.setName("gzipFilter");
        registrationBean.addUrlPatterns("/*");
        // 必须在 RequestBodyCacheFilter 之前执行，确保下游 filter/controller 拿到的是解压后的 body
        registrationBean.setOrder(WebFilterOrderEnum.GZIP_FILTER);
        return registrationBean;
    }
}
