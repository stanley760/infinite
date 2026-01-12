package io.adana.infinite.framework.cache.lettuce.cache;

import io.adana.infinite.framework.cache.common.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.common.core.support.external.ExternalCacheConfig;
import io.adana.infinite.framework.cache.lettuce.manager.LettuceRedisConnectionManager;
import io.lettuce.core.AbstractRedisClient;
import io.lettuce.core.api.StatefulConnection;
import io.lettuce.core.pubsub.StatefulRedisPubSubConnection;
import lombok.Getter;
import lombok.Setter;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2026/01/05 15:01
 **/
@Getter
@Setter
public class LettuceRedisCacheConfig<K, V> extends ExternalCacheConfig<K, V> {

    private AbstractRedisClient redisClient;

    private StatefulConnection<K, V> connection;

    private StatefulRedisPubSubConnection<K, V> pubSubConnection;

    private LettuceRedisConnectionManager<K, V> manager = (LettuceRedisConnectionManager<K, V>) LettuceRedisConnectionManager.defaultManager();

    private long asyncResultTimeoutInMillis = CacheConstant.ASYNC_RESULT_TIMEOUT.toMillis();


}
