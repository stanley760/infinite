package io.adana.infinite.framework.web.config;

import io.adana.infinite.framework.common.biz.logger.ApiAccessLogCommonApi;
import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.domain.enums.WebFilterOrderEnum;
import io.adana.infinite.framework.common.utils.type.*;
import io.adana.infinite.framework.web.filters.ApiAccessLogFilter;
import io.adana.infinite.framework.web.interceptor.ApiAccessLogInterceptor;
import jakarta.servlet.Filter;
import java.util.List;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.databind.BeanDescription;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.SerializationConfig;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.ser.BeanPropertyWriter;
import tools.jackson.databind.ser.ValueSerializerModifier;

/**
 * webmvc 配置类
 *
 * @author sakura
 */
@AutoConfiguration(after = InfiniteAutoConfiguration.class)
@ComponentScan(basePackages = "io.adana.infinite.framework.web.**")
public class WebMvcConfig implements WebMvcConfigurer {

    @DubboReference(version = RpcConstant.INFRABASE_VERSION, group = RpcConstant.INFRABASE_GROUP)
    private ApiAccessLogCommonApi apiAccessLogApi;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new ApiAccessLogInterceptor());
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

    public static <T extends Filter> FilterRegistrationBean<T> createFilterBean(
            T filter, Integer order) {
        FilterRegistrationBean<T> bean = new FilterRegistrationBean<>(filter);
        bean.setOrder(order);
        return bean;
    }

    /**
     * Web 响应对 null 值的格式化模块（仅 Servlet 应用）。
     *
     * <p>展示层关注点：把 null 字段格式化为空串/空数组等，前端不再收到 null。核心序列化约定（命名、 时间戳、Long、inclusion、特性）已由 {@code
     * InfiniteJacksonAutoConfiguration} 统一提供， 此处只补充 Web 专有的 null 格式化。以 module Bean 暴露后，Spring Boot
     * 会自动注册到主 {@code JsonMapper}，无需再自建 {@code JacksonJsonHttpMessageConverter}。
     *
     * @return JacksonModule
     */
    @Bean
    public JacksonModule webResponseNullFormatModule() {
        return new SimpleModule("WebResponseNullFormatModule")
                .setSerializerModifier(
                        new ValueSerializerModifier() {
                            @Override
                            public List<BeanPropertyWriter> changeProperties(
                                    SerializationConfig config,
                                    BeanDescription.Supplier beanDesc,
                                    List<BeanPropertyWriter> beanProperties) {
                                for (BeanPropertyWriter beanProperty : beanProperties) {
                                    new TypeDealContext(new ArrayType()).dealType(beanProperty);
                                    new TypeDealContext(new BoolType()).dealType(beanProperty);
                                    new TypeDealContext(new DateTimeType()).dealType(beanProperty);
                                    new TypeDealContext(new MapType()).dealType(beanProperty);
                                    new TypeDealContext(new NumberType()).dealType(beanProperty);
                                    new TypeDealContext(new StringType()).dealType(beanProperty);
                                }
                                return beanProperties;
                            }
                        });
    }
}
