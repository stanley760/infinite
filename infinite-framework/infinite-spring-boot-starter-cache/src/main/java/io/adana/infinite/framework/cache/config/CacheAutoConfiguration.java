package io.adana.infinite.framework.cache.config;

import io.adana.infinite.framework.cache.config.constant.CacheConstant;
import io.adana.infinite.framework.cache.config.domain.CacheProperties;
import io.adana.infinite.framework.cache.config.redis.RedisAutoConfiguration;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * @author stanley
 * @version v1.0
 * @description cache initializing autoConfiguration class.
 * @date 2025/05/07 10:28
 **/
@Configuration(proxyBeanMethods = false)
@AutoConfigureBefore(
        value = {},
        name = {}
)
@Import({RedisAutoConfiguration.class,})
@ConditionalOnProperty(prefix = CacheConstant.PREFIX, name = "enabled", havingValue = "true", matchIfMissing = true)
public class CacheAutoConfiguration implements InitializingBean {

    // private final CacheProperties cacheProperties;

    @Override
    public void afterPropertiesSet() throws Exception {

    }
}
