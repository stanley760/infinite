package io.adana.infinite.infrabase.biz.infrastructure.config;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JustAuth 社交平台配置
 *
 * <p>配置来源：Nacos {@code justauth.type.{platform}.client-id/client-secret/redirect-uri/scopes}。
 * platform = {@code SocialTypeEnum.name().toLowerCase()}（github/google/dingtalk/lark），新增平台必须保持该约定。
 *
 * <p>不使用 justauth-spring-boot-starter（其自动装配基于 Spring Boot 2.x 的 spring.factories 机制，Boot 3+ 不生效），
 * 仅引入 JustAuth 核心库 + 自研 {@code JustAuthRequestFactory} 装配。
 *
 * @author stanley
 */
@Data
@ConfigurationProperties(prefix = "justauth")
public class JustAuthProperties {

    /** 各平台客户端配置，key = platform（小写枚举名） */
    private Map<String, TypeConfig> type = new HashMap<>();

    @Data
    public static class TypeConfig {

        /** 应用 ID */
        private String clientId;

        /** 应用密钥 */
        private String clientSecret;

        /** 回调地址（前端回调页字面地址，需与各平台后台配置一致） */
        private String redirectUri;

        /** 授权 scope（可选，部分平台有默认值） */
        private List<String> scopes;
    }
}
