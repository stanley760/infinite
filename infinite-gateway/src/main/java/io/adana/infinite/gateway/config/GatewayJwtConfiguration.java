package io.adana.infinite.gateway.config;

import io.adana.infinite.framework.common.utils.jwt.JwtTokenVerifier;
import io.adana.infinite.framework.common.utils.jwt.RemoteJwksPublicKeyProvider;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * JWT 本地验签配置（网关，校验方）
 *
 * <p>仅在配置 {@code infinite.security.jwt.jwks-uri} 时启用；公钥启动拉取 + 定时刷新 + 未知 kid 强制刷新，与
 * security-starter（servlet 侧）的装配逻辑保持一致。
 *
 * @author stanley
 */
@Configuration
@ConditionalOnProperty(prefix = "infinite.security.jwt", name = "jwks-uri")
public class GatewayJwtConfiguration {

    @Bean(destroyMethod = "close")
    public RemoteJwksPublicKeyProvider jwksPublicKeyProvider(
            @Value("${infinite.security.jwt.jwks-uri}") String jwksUri,
            @Value("${infinite.security.jwt.cache-refresh:10m}") Duration refreshInterval) {
        return new RemoteJwksPublicKeyProvider(jwksUri, refreshInterval);
    }

    /** JWT 本地验签器（RS256 固定算法，必验 iss/exp/tid） */
    @Bean
    @ConditionalOnBean(RemoteJwksPublicKeyProvider.class)
    public JwtTokenVerifier jwtTokenVerifier(
            @Value("${infinite.security.jwt.issuer:infinite-system}") String issuer,
            RemoteJwksPublicKeyProvider publicKeyProvider) {
        return new JwtTokenVerifier(issuer, publicKeyProvider);
    }
}
