package io.adana.infinite.system.infrastructure.security;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * JWT 签发方配置（system 专属，前缀 infinite.security.jwt）
 *
 * <p>校验方（网关 / security-starter）使用同名前缀但仅消费 issuer / jwks-uri。
 */
@Data
@Component
@ConfigurationProperties(prefix = "infinite.security.jwt")
public class JwtIssuerProperties {

    /** 签发方标识（iss claim），校验方必须配置一致值 */
    private String issuer = "infinite-system";

    /**
     * RS256 私钥（PKCS#8 PEM 或 Base64，推荐经 KMS/环境变量注入，不进 git）
     *
     * <p>未配置时走集群共享模式：首次启动自动生成 2048 位密钥对并落库（t_oauth2_jwt_key）， 全集群节点共用同一把密钥，重启不失效
     */
    private String privateKey;

    /** 密钥编号（kid，JWS header 携带）；轮换时更新。未配置时使用密钥指纹 */
    private String keyId;
}
