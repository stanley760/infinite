package io.adana.infinite.framework.cache.core.condition;

import io.adana.infinite.framework.cache.core.constant.CacheConstant;

/**
 * @author stanley
 * @description: Caffeine cache condition
 * @date 2025-05-14 16:28
 * @version 1.0
 */
public class CaffeineCondition extends CacheCondition {

    public CaffeineCondition() {
        super(CacheConstant.CAFFEINE);
    }
}
