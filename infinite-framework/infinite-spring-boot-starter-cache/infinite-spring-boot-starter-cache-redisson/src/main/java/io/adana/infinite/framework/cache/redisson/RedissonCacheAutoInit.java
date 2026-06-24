package io.adana.infinite.framework.cache.redisson;

import io.adana.infinite.framework.cache.common.config.init.ExternalCacheAutoInitialize;
import io.adana.infinite.framework.cache.core.builder.CacheBuilder;
import io.adana.infinite.framework.cache.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.core.domain.ConfigProperty;
import io.adana.infinite.framework.cache.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.redisson.builder.RedissonCacheBuilder;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.redisson.api.RedissonClient;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2026/03/16 17:21
 */
public class RedissonCacheAutoInit extends ExternalCacheAutoInitialize<RedissonCacheBuilder>
        implements ApplicationContextAware {
    private ApplicationContext applicationContext;

    @Override
    public List<String> getCacheTypes() {
        return List.of(CacheConstant.REDISSON);
    }

    @Override
    public CacheBuilder<RedissonCacheBuilder> initCache(ConfigProperty property, String prefix) {
        Map<String, RedissonClient> beans =
                this.applicationContext.getBeansOfType(RedissonClient.class);
        if (beans.isEmpty()) {
            throw new CacheConfigException("no RedissonClient bean found");
        }
        RedissonClient redissonClient = beans.values().iterator().next();
        if (beans.size() > 1) {
            final String redissonClientName = property.getProperty("redissonClient");
            if (Objects.isNull(redissonClientName) || redissonClientName.isEmpty()) {
                throw new CacheConfigException(
                        "redissonClient is required, because there is multiple RedissonClient in spring context.");
            }
            if (!beans.containsKey(redissonClientName)) {
                throw new CacheConfigException(
                        "there is no any of named RedissonClient in spring context.");
            }
            redissonClient = beans.get(redissonClientName);
        }
        RedissonCacheBuilder builder =
                RedissonCacheBuilder.newBuilder().redissonClient(redissonClient);
        parseGeneralConfig(builder, property);
        return builder;
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }
}
