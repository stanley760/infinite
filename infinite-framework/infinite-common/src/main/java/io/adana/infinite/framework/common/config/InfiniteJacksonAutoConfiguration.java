package io.adana.infinite.framework.common.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import io.adana.infinite.framework.common.utils.json.NumberSerializer;
import io.adana.infinite.framework.common.utils.json.TimestampLocalDateTimeDeserializer;
import io.adana.infinite.framework.common.utils.json.TimestampLocalDateTimeSerializer;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

/**
 * Infinite 全局 Jackson 自动配置（单一事实源）。
 *
 * <p>把序列化/反序列化的全局约定收敛到这一处，供所有应用（system 的 Web MVC、gateway 的 WebFlux、 以及 {@link JacksonUtil}
 * 静态工具）共用同一个 {@link JsonMapper}，杜绝生产端与消费端配置漂移。
 *
 * <p>核心模块 {@link #infiniteCoreJacksonModule()} 与定制器 {@link #infiniteCoreJacksonCustomizer()} 均以
 * Bean 形式暴露：Spring Boot 4 会自动把 {@link JacksonModule} 注册到主 {@link JsonMapper} Bean， 并把所有 {@link
 * JsonMapperBuilderCustomizer} 应用到其 Builder 上，各应用无需再手动接入。
 *
 * <p>Web 响应对 null 值的格式化属于展示层关注点，由 web starter 单独提供模块，仅作用于 Servlet 应用。
 *
 * @author stanley
 */
@AutoConfiguration
@ConditionalOnClass({JsonMapper.class, JsonMapperBuilderCustomizer.class})
public class InfiniteJacksonAutoConfiguration {

    private static final Logger logger =
            LoggerFactory.getLogger(InfiniteJacksonAutoConfiguration.class);

    /**
     * 核心序列化/反序列化模块（ser/deser），所有应用共用。
     *
     * <p>放在 module 而非 customizer：ser/deser 天然可组合（多个 module 叠加，互不覆盖）。
     *
     * @return JacksonModule
     */
    @Bean
    public JacksonModule infiniteCoreJacksonModule() {
        return new SimpleModule("InfiniteCoreModule")
                // LocalDateTime 统一为毫秒时间戳
                .addSerializer(LocalDateTime.class, TimestampLocalDateTimeSerializer.INSTANCE)
                .addDeserializer(LocalDateTime.class, TimestampLocalDateTimeDeserializer.INSTANCE)
                // Long 超出 JS 安全整数 (2^53-1) 转字符串，避免前端精度丢失
                .addSerializer(Long.class, NumberSerializer.INSTANCE)
                .addSerializer(Long.TYPE, NumberSerializer.INSTANCE);
    }

    /**
     * Mapper 级配置（命名 / inclusion / 特性开关），所有应用共用。
     *
     * <p>放在 customizer 而非 module：{@code propertyNamingStrategy}、{@code
     * changeDefaultPropertyInclusion} 与 Feature 都是 Builder 级配置，无法由 module 承载。
     *
     * @return JsonMapperBuilderCustomizer
     */
    @Bean
    public JsonMapperBuilderCustomizer infiniteCoreJacksonCustomizer() {
        return builder ->
                builder.propertyNamingStrategy(PropertyNamingStrategies.LOWER_CAMEL_CASE)
                        .changeDefaultPropertyInclusion(
                                v -> v.withValueInclusion(JsonInclude.Include.NON_NULL))
                        .disable(SerializationFeature.FAIL_ON_EMPTY_BEANS)
                        .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }

    /**
     * 用主 {@link JsonMapper} Bean 初始化 {@link JacksonUtil}，保证静态工具与 Spring 容器一致。
     *
     * <p>注入的是完成全部 module/customizer 装配后的主 mapper，因此静态工具与 Web 编解码完全同源。
     *
     * @return JacksonUtil
     */
    @Bean
    @SuppressWarnings("InstantiationOfUtilityClass")
    public JacksonUtil infiniteJacksonUtil(JsonMapper jsonMapper) {
        JacksonUtil.init(jsonMapper);
        logger.info("[init][全局 JacksonUtil 初始化完成]");
        return new JacksonUtil();
    }
}
