package io.adana.infinite.framework.cache.config.condition;

import io.adana.infinite.framework.cache.config.constant.CacheConstant;

/**
 * @author stanley
 * @description: the client jedis
 * @datetime 2025-05-14 16:12
 * @version: 1.0
 */
public class JedisCondition extends CacheCondition {

    public JedisCondition() {
        super(CacheConstant.jedis);
    }
}
