package io.adana.infinite.framework.cache.springdata.builder;

import io.adana.infinite.framework.cache.core.builder.ExternalCacheBuilder;
import io.adana.infinite.framework.cache.core.manager.BroadcastManager;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.springdata.cache.RedisSpringDataCache;
import io.adana.infinite.framework.cache.springdata.config.RedisSpringDataCacheConfig;
import io.adana.infinite.framework.cache.springdata.manage.SpringDataBroadcastManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

/**
 * Created on 2019/4/21.
 *
 * @author ss
 */
@Slf4j
@SuppressWarnings({"unchecked"})
public class RedisSpringDataCacheBuilder extends ExternalCacheBuilder<RedisSpringDataCacheBuilder> {

    public RedisSpringDataCacheBuilder() {
        buildFunc((c) -> new RedisSpringDataCache<>((RedisSpringDataCacheConfig<?, ?>) c));
    }

    public static RedisSpringDataCacheBuilder newBuilder() {
        return new RedisSpringDataCacheBuilder();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <K, V> RedisSpringDataCacheConfig<K, V> getConfig() {
        if (this.config == null) {
            this.config = new RedisSpringDataCacheConfig<>();
        }
        return (RedisSpringDataCacheConfig<K, V>) this.config;
    }

    @Override
    public boolean supportBroadcast() {
        return true;
    }

    @Override
    public <K, V> BroadcastManager<K, V> createBroadcastManager(CacheManager<K, V> cacheManager) {
        RedisSpringDataCacheConfig<K, V> config =
                (RedisSpringDataCacheConfig<K, V>) getConfig().clone();

        return new SpringDataBroadcastManager<>(cacheManager, config);
    }

    public RedisSpringDataCacheBuilder connectionFactory(RedisConnectionFactory connectionFactory) {
        getConfig().setConnectionFactory(connectionFactory);
        return self();
    }

    public void setConnectionFactory(RedisConnectionFactory connectionFactory) {
        getConfig().setConnectionFactory(connectionFactory);
    }

    public RedisSpringDataCacheBuilder listenerContainer(
            RedisMessageListenerContainer listenerContainer) {
        getConfig().setListenerContainer(listenerContainer);
        return self();
    }

    public void setListenerContainer(RedisMessageListenerContainer listenerContainer) {
        getConfig().setListenerContainer(listenerContainer);
    }
}
