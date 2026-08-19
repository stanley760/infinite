package io.adana.infinite.infrabase.biz.infrastructure.config;

import io.adana.infinite.infrabase.biz.domain.service.social.JustAuthRequestFactory;
import io.adana.infinite.infrabase.biz.domain.service.social.RedisAuthStateCache;
import lombok.RequiredArgsConstructor;
import org.redisson.api.RedissonClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * JustAuth 装配配置
 *
 * <p>仅引入 JustAuth 核心库（不引入 justauth-spring-boot-starter，其对 Boot 3+ 无效）， 由本配置装配属性、Redis state 缓存与
 * {@link JustAuthRequestFactory}。
 *
 * @author stanley
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(JustAuthProperties.class)
@RequiredArgsConstructor
public class JustAuthConfiguration {

    private final RedissonClient redissonClient;

    /** state 防 CSRF：Redis 存储（TTL 10min，一次性消费），替代 JustAuth 默认的进程内缓存 */
    @Bean
    public RedisAuthStateCache redisAuthStateCache() {
        return new RedisAuthStateCache(redissonClient);
    }
}
