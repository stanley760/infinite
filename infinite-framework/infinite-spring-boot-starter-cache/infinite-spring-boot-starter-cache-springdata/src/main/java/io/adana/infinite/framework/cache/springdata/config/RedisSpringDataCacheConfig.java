package io.adana.infinite.framework.cache.springdata.config;

import io.adana.infinite.framework.cache.common.core.support.external.ExternalCacheConfig;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

/**
 *
 * @author stanley
 */
@Getter
@Setter
public class RedisSpringDataCacheConfig<K, V> extends ExternalCacheConfig<K, V> {

    private RedisConnectionFactory connectionFactory;

    /**
     * optional.
     */
    private RedisMessageListenerContainer listenerContainer;

}
