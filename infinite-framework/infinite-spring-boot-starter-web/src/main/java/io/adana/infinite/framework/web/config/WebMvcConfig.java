package io.adana.infinite.framework.web.config;

import io.adana.infinite.framework.common.utils.type.*;
import java.util.List;

import io.adana.infinite.framework.web.interceptor.ApiAccessLogInterceptor;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.databind.BeanDescription;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.SerializationConfig;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.ser.BeanPropertyWriter;
import tools.jackson.databind.ser.BeanSerializerFactory;
import tools.jackson.databind.ser.ValueSerializerModifier;

/**
 * webmvc 配置类
 *
 * @author sakura
 */
@EnableWebMvc
@Configuration
@ComponentScan(basePackages = "io.adana.infinite.framework.web.**")
public class WebMvcConfig implements WebMvcConfigurer {

    /** 跨域请求过滤器 */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                // config all origins visited.
                .allowedOrigins("*")
                // allow cookies to visit
                .allowCredentials(true)
                // allow all type method
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                // config the white list of header settings.
                .allowedHeaders("*")
                // the max time out.(the unit in seconds, that is one hour)
                .maxAge(3600);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new ApiAccessLogInterceptor());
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
