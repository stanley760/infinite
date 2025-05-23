package io.adana.infinite.framework.cache.config.condition;

import io.adana.infinite.framework.cache.config.constant.CacheConstant;

/**
 * @description: redisson condition
 * used in {@link io.adana.infinite.framework.cache.config.redisson.RedissonAutoConfiguration}
 * @author      stanley
 * @datetime    2025-05-14 15:31
 * @version:    1.0
 */
public class RedissonCondition extends CacheCondition {
    public RedissonCondition() {
        super(CacheConstant.REDISSON);
    }
}
