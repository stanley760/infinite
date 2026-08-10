package io.adana.infinite.framework.web.config;

import com.google.common.collect.Maps;
import io.adana.infinite.framework.common.biz.logger.ApiAccessLogCommonApi;
import io.adana.infinite.framework.common.biz.logger.ApiErrorLogCommonApi;
import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.domain.enums.WebFilterOrderEnum;
import io.adana.infinite.framework.web.domain.po.FileUploadProperties;
import io.adana.infinite.framework.web.exception.GlobalExceptionHandler;
import io.adana.infinite.framework.web.exception.GlobalResponseBodyHandler;
import io.adana.infinite.framework.web.filters.ApiAccessLogFilter;
import io.adana.infinite.framework.web.filters.CacheRequestBodyFilter;
import io.adana.infinite.framework.web.utils.WebFrameworkUtil;
import jakarta.servlet.Filter;
import java.util.Map;
import java.util.function.Predicate;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.webmvc.autoconfigure.WebMvcRegistrations;
import org.springframework.context.annotation.Bean;
import org.springframework.core.annotation.Order;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * @author ss
 */
@AutoConfiguration
@EnableConfigurationProperties({WebProperties.class, FileUploadProperties.class})
public class InfiniteAutoConfiguration {

    /** 应用名 */
    @Value("${spring.application.name}")
    private String applicationName;

    @DubboReference(version = RpcConstant.INFRABASE_VERSION, group = RpcConstant.INFRABASE_GROUP)
    private ApiAccessLogCommonApi apiAccessLogApi;

    public static <T extends Filter> FilterRegistrationBean<T> createFilterBean(
            T filter, Integer order) {
        FilterRegistrationBean<T> bean = new FilterRegistrationBean<>(filter);
        bean.setOrder(order);
        return bean;
    }

    @Bean
    public WebMvcRegistrations webMvcRegistrations(WebProperties webProperties) {
        return new WebMvcRegistrations() {

            @Override
            public RequestMappingHandlerMapping getRequestMappingHandlerMapping() {
                RequestMappingHandlerMapping mapping = new RequestMappingHandlerMapping();
                // 实例化时就带上前缀
                mapping.setPathPrefixes(buildPathPrefixes(webProperties));
                return mapping;
            }

            /** 构建 prefix → 匹配条件的映射 */
            private Map<String, Predicate<Class<?>>> buildPathPrefixes(
                    WebProperties webProperties) {
                AntPathMatcher antPathMatcher = new AntPathMatcher(".");
                Map<String, Predicate<Class<?>>> pathPrefixes =
                        Maps.newLinkedHashMapWithExpectedSize(2);
                putPathPrefix(pathPrefixes, webProperties.getAdminApi(), antPathMatcher);
                putPathPrefix(pathPrefixes, webProperties.getAppApi(), antPathMatcher);
                return pathPrefixes;
            }

            /** 设置 API 前缀，仅仅匹配 controller 包下的 */
            private void putPathPrefix(
                    Map<String, Predicate<Class<?>>> pathPrefixes,
                    WebProperties.Api api,
                    AntPathMatcher matcher) {
                if (api == null || StringUtils.hasLength(api.getPrefix())) {
                    return;
                }
                pathPrefixes.put(
                        api.getPrefix(), // api 前缀
                        clazz ->
                                clazz.isAnnotationPresent(RestController.class)
                                        && matcher.match(
                                                api.getController(), clazz.getPackage().getName()));
            }
        };
    }

    @Bean
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    public GlobalExceptionHandler globalExceptionHandler(ApiErrorLogCommonApi apiErrorLogApi) {
        return new GlobalExceptionHandler(applicationName, apiErrorLogApi);
    }

    @Bean
    public GlobalResponseBodyHandler globalResponseBodyHandler() {
        return new GlobalResponseBodyHandler();
    }

    // ========== Filter 相关 ==========

    @Bean
    @SuppressWarnings("InstantiationOfUtilityClass")
    public WebFrameworkUtil webFrameworkUtils(WebProperties webProperties) {
        // 由于 WebFrameworkUtils 需要使用到 webProperties 属性，所以注册为一个 Bean
        return new WebFrameworkUtil(webProperties);
    }

    /** 创建 CorsFilter Bean，解决跨域问题 */
    @Bean
    @Order(value = WebFilterOrderEnum.CORS_FILTER) // 特殊：修复因执行顺序影响到跨域配置不生效问题
    public FilterRegistrationBean<CorsFilter> corsFilterBean() {
        // 创建 CorsConfiguration 对象
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowCredentials(true);
        // 设置访问源地址
        config.addAllowedOriginPattern("*");
        // 设置访问源请求头
        config.addAllowedHeader("*");
        // 设置访问源请求方法
        config.addAllowedMethod("*");
        // 创建 UrlBasedCorsConfigurationSource 对象
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        // 对接口配置跨域设置
        source.registerCorsConfiguration("/**", config);
        return createFilterBean(new CorsFilter(source), WebFilterOrderEnum.CORS_FILTER);
    }

    /** 创建 RequestBodyCacheFilter Bean，可重复读取请求内容 */
    @Bean
    public FilterRegistrationBean<CacheRequestBodyFilter> requestBodyCacheFilter() {
        return createFilterBean(
                new CacheRequestBodyFilter(), WebFilterOrderEnum.REQUEST_BODY_CACHE_FILTER);
    }

    @Bean
    @ConditionalOnProperty(prefix = "infinite.access-log", value = "enable", matchIfMissing = true)
    public FilterRegistrationBean<ApiAccessLogFilter> apiAccessLogFilter(
            WebProperties webProperties,
            @Value("${spring.application.name}") String applicationName) {
        ApiAccessLogFilter filter =
                new ApiAccessLogFilter(webProperties, applicationName, apiAccessLogApi);
        return createFilterBean(filter, WebFilterOrderEnum.API_ACCESS_LOG_FILTER);
    }
}
