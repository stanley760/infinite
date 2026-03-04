package io.adana.infinite.framework.cache.springdata.condition;

import io.adana.infinite.framework.cache.common.core.condition.CacheCondition;
import io.adana.infinite.framework.cache.common.core.constant.CacheConstant;

/**
 * @author stanley
 * @description:
 * @datetime 2026-03-04 15:28
 * @version: 1.0
 */
public class RedisSpringDataCondition extends CacheCondition {
    public RedisSpringDataCondition() {
        super(CacheConstant.SPRING_DATA);
    }
}
