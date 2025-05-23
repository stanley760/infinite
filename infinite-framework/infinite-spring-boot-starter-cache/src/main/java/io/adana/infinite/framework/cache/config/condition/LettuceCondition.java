package io.adana.infinite.framework.cache.config.condition;

import io.adana.infinite.framework.cache.config.constant.CacheConstant;

/**
 * @author stanley
 * @description: the condition for lettuce
 * @datetime 2025-05-14 15:54
 * @version: 1.0
 */
public class LettuceCondition extends CacheCondition {
    public LettuceCondition() {
        super(CacheConstant.LETTUCE);
    }
}
