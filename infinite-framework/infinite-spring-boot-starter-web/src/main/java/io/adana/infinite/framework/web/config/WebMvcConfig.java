package io.adana.infinite.framework.web.config;

import io.adana.infinite.framework.common.biz.logger.ApiAccessLogCommonApi;
import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.domain.enums.WebFilterOrderEnum;
import io.adana.infinite.framework.common.utils.type.*;
import io.adana.infinite.framework.web.filters.ApiAccessLogFilter;
import io.adana.infinite.framework.web.interceptor.ApiAccessLogInterceptor;
import jakarta.servlet.Filter;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.databind.BeanDescription;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.SerializationConfig;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.ser.BeanPropertyWriter;
import tools.jackson.databind.ser.BeanSerializerFactory;
import tools.jackson.databind.ser.ValueSerializerModifier;

import java.util.List;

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
     * 配置转化消息
     *
     * @param builder Server builder
     */
    @Override
    public void configureMessageConverters(HttpMessageConverters.ServerBuilder builder) {
        JsonMapper build =
                JsonMapper.builder()
                        .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                        // 处理Null
                        .serializerFactory(
                                BeanSerializerFactory.instance.withSerializerModifier(
                                        new ValueSerializerModifier() {
                                            @Override
                                            public List<BeanPropertyWriter> changeProperties(
                                                    SerializationConfig config,
                                                    BeanDescription.Supplier beanDesc,
                                                    List<BeanPropertyWriter> beanProperties) {
                                                for (BeanPropertyWriter beanProperty :
                                                        beanProperties) {

                                                    TypeDealContext arrayCtx =
                                                            new TypeDealContext(new ArrayType());
                                                    TypeDealContext boolCtx =
                                                            new TypeDealContext(new BoolType());
                                                    TypeDealContext dateCtx =
                                                            new TypeDealContext(new DateTimeType());
                                                    TypeDealContext mapCtx =
                                                            new TypeDealContext(new MapType());
                                                    TypeDealContext numbCtx =
                                                            new TypeDealContext(new NumberType());
                                                    TypeDealContext strCtx =
                                                            new TypeDealContext(new StringType());

                                                    arrayCtx.dealType(beanProperty);
                                                    boolCtx.dealType(beanProperty);
                                                    dateCtx.dealType(beanProperty);
                                                    mapCtx.dealType(beanProperty);
                                                    numbCtx.dealType(beanProperty);
                                                    strCtx.dealType(beanProperty);
                                                }
                                                return beanProperties;
                                            }
                                        }))
                        .build();
        builder.addCustomConverter(new JacksonJsonHttpMessageConverter(build));
    }
}
