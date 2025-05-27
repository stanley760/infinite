package io.adana.infinite.framework.cache.redisson;

import io.adana.infinite.framework.cache.common.core.constant.CacheConstant;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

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
//@Import()
@ConditionalOnProperty(prefix = CacheConstant.PREFIX, name = "enabled", havingValue = "true", matchIfMissing = true)
public class RedissonCacheAutoConfiguration implements InitializingBean {

    // private final CacheProperties cacheProperties;

    @Override
    public void afterPropertiesSet() throws Exception {

    }
}
