package io.adana.infinite.framework.cache.config.condition;

import io.adana.infinite.framework.cache.config.constant.CacheConstant;

/**
 * @author stanley
 * @description: Caffeine cache condition TODO
 * @datetime 2025-05-14 16:28
 * @version: 1.0
 */
public class CaffeineCondition extends CacheCondition {

    public CaffeineCondition() {
        super(CacheConstant.CAFFEINE);
    }
}
