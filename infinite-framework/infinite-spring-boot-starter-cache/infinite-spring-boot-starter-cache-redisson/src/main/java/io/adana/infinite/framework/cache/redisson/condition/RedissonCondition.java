package io.adana.infinite.framework.cache.redisson.condition;

import io.adana.infinite.framework.cache.core.condition.CacheCondition;
import io.adana.infinite.framework.cache.core.constant.CacheConstant;

/**
 * @description: redisson condition
 * used in {@link io.adana.infinite.framework.cache.redisson.RedissonCacheAutoConfiguration}
 * @author      stanley
 * @date    2025-05-14 15:31
 * @version    1.0
 */
public class RedissonCondition extends CacheCondition {
    public RedissonCondition() {
        super(CacheConstant.REDISSON);
    }
}
