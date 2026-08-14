package io.adana.infinite.gateway.config;

import org.springframework.boot.http.codec.CodecCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.codec.json.JacksonJsonDecoder;
import org.springframework.http.codec.json.JacksonJsonEncoder;
import tools.jackson.databind.json.JsonMapper;

/**
 * 网关 Jackson 配置。
 *
 * <p>核心 Jackson 约定（命名、时间戳、Long、inclusion、特性、{@code JacksonUtil} 初始化）已由 {@code
 * InfiniteJacksonAutoConfiguration} 以 {@code JacksonModule} + {@code JsonMapperBuilderCustomizer}
 * Bean 统一提供并自动应用，本类不再重复声明。这里仅做 WebFlux 专属的一件事：强制编解码器使用同一个 主 {@link JsonMapper}，保证 WebFlux 的 JSON
 * 编解码与 {@code JacksonUtil} 完全一致。
 *
 * @author stanley
 */
@Configuration
public class GatewayJacksonConfiguration {

    /** WebFlux 场景：强制默认编解码器使用同一个主 JsonMapper，与 JacksonUtil 保持一致。 */
    @Bean
    public CodecCustomizer unifyJackson(JsonMapper mapper) {
        return configurer -> {
            configurer.defaultCodecs().jacksonJsonDecoder(new JacksonJsonDecoder(mapper));
            configurer.defaultCodecs().jacksonJsonEncoder(new JacksonJsonEncoder(mapper));
        };
    }
}
