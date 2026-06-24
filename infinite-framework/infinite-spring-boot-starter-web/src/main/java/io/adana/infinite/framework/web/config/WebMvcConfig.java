package io.adana.infinite.framework.web.config;

import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.SerializationConfig;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import com.fasterxml.jackson.databind.ser.BeanSerializerModifier;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import io.adana.infinite.framework.common.utils.type.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * @author sakura
 * @description webmvc 配置类
 */
@EnableWebMvc
@Configuration
@ComponentScan(basePackages = "io.adana.infinite.framework.web.**")
public class WebMvcConfig implements WebMvcConfigurer {

    /**
     * 处理时间的格式
     *
     * @return LocalDateTimeSerializer
     */
    @Bean
    public LocalDateTimeSerializer localDateTimeSerializer() {
        return new LocalDateTimeSerializer(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /**
     * 跨域请求过滤器
     *
     * @param registry
     */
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
    public void addInterceptors(InterceptorRegistry registry) {}

    /**
     * 配置转化消息
     *
     * @param converters List
     */
    @Override
    public void configureMessageConverters(List<HttpMessageConverter<?>> converters) {
        ObjectMapper build =
                new Jackson2ObjectMapperBuilder()
                        .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                        .serializerByType(LocalDateTime.class, localDateTimeSerializer())
                        .build();
        // 处理Null
        build.setSerializerFactory(
                build.getSerializerFactory()
                        .withSerializerModifier(
                                new BeanSerializerModifier() {
                                    @Override
                                    public List<BeanPropertyWriter> changeProperties(
                                            SerializationConfig config,
                                            BeanDescription beanDesc,
                                            List<BeanPropertyWriter> beanProperties) {
                                        for (BeanPropertyWriter beanProperty : beanProperties) {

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
                                }));
        converters.add(new MappingJackson2HttpMessageConverter(build));
    }
}
