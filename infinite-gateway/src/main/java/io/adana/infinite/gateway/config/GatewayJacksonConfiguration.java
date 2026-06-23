package io.adana.infinite.gateway.config;

import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;
import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import io.adana.infinite.framework.common.utils.json.NumberSerializer;
import io.adana.infinite.framework.common.utils.json.TimestampLocalDateTimeDeserializer;
import io.adana.infinite.framework.common.utils.json.TimestampLocalDateTimeSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.http.codec.CodecCustomizer;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.codec.json.JacksonJsonDecoder;
import org.springframework.http.codec.json.JacksonJsonEncoder;

import java.time.LocalDateTime;

@Configuration
public class GatewayJacksonConfiguration {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    /**
     * 从 Builder 源头定制，通过 JsonMapperBuilderCustomizer 注册自定义 Module
     */
    @Bean
    public JsonMapperBuilderCustomizer ldtEpochMillisCustomizer() {
        return builder -> builder.addModule(timestampSupportModuleBean());
    }

    /**
     * 以 Bean 形式暴露 JacksonModule（Boot 会自动注册到所有 JsonMapper）
     * <p>
     * Jackson 3 中 SimpleModule 继承 JacksonModule（替代 Jackson 2 的 Module 接口）
     */
    @Bean
    public JacksonModule timestampSupportModuleBean() {
        SimpleModule m = new SimpleModule("TimestampSupportModule");
        m.addSerializer(Long.class, NumberSerializer.INSTANCE);
        m.addSerializer(Long.TYPE, NumberSerializer.INSTANCE);
        m.addSerializer(LocalDateTime.class, TimestampLocalDateTimeSerializer.INSTANCE);
        m.addDeserializer(LocalDateTime.class, TimestampLocalDateTimeDeserializer.INSTANCE);
        return m;
    }

    /**
     * 初始化全局 JsonUtils，直接使用主 JsonMapper
     */
    @Bean
    @SuppressWarnings("InstantiationOfUtilityClass")
    public JacksonUtil jsonUtils(JsonMapper jsonMapper) {
        JacksonUtil.init(jsonMapper);
        logger.info("[init][初始化 JsonUtils 成功]");
        return new JacksonUtil();
    }

    /**
     * WebFlux 场景：强制默认编解码器使用同一个 JsonMapper
     */
    @Bean
    public CodecCustomizer unifyJackson(JsonMapper mapper) {
        return configurer -> {
            configurer.defaultCodecs().jacksonJsonDecoder(new JacksonJsonDecoder(mapper));
            configurer.defaultCodecs().jacksonJsonEncoder(new JacksonJsonEncoder(mapper));
        };
    }
}
