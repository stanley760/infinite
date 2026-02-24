package io.adana.infinite.framework.cache.jedis.condition;


import io.adana.infinite.framework.cache.common.core.condition.CacheCondition;
import io.adana.infinite.framework.cache.common.core.constant.CacheConstant;

/**
 * @author stanley
 * @description: the client jedis
 * @datetime 2025-05-14 16:12
 * @version: 1.0
 */
public class JedisCondition extends CacheCondition {

    public JedisCondition() {
        super(CacheConstant.JEDIS);
    }
}
