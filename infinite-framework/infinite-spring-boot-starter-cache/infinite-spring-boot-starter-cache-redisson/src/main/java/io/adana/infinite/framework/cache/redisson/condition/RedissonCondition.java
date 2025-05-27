package io.adana.infinite.framework.cache.redisson.condition;

import io.adana.infinite.framework.cache.common.core.condition.CacheCondition;
import io.adana.infinite.framework.cache.common.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.redisson.redisson.RedissonAutoConfiguration;

/**
 * @description: redisson condition
 * used in {@link RedissonAutoConfiguration}
 * @author      stanley
 * @datetime    2025-05-14 15:31
 * @version:    1.0
 */
public class RedissonCondition extends CacheCondition {
    public RedissonCondition() {
        super(CacheConstant.REDISSON);
    }
}
