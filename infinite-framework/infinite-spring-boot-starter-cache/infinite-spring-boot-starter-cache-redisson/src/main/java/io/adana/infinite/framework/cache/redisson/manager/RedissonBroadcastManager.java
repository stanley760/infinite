package io.adana.infinite.framework.cache.redisson.manager;

import io.adana.infinite.framework.cache.core.domain.response.CacheResp;
import io.adana.infinite.framework.cache.core.manager.BroadcastManager;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.core.support.SquashedLogger;
import io.adana.infinite.framework.cache.core.support.message.CacheMessage;
import io.adana.infinite.framework.cache.redisson.config.RedissonCacheConfig;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2026/03/16 15:57
 */
public class RedissonBroadcastManager<K, V> extends BroadcastManager<K, V> {

    private static final Logger logger = LoggerFactory.getLogger(RedissonBroadcastManager.class);

    private final RedissonCacheConfig<K, V> config;

    private final String channel;

    private final RedissonClient client;
    private final ReentrantLock lock = new ReentrantLock();
    private volatile int subscribeId;

    public RedissonBroadcastManager(
            final CacheManager<K, V> cacheManager, RedissonCacheConfig<K, V> config) {
        super(cacheManager);
        checkConfig(config);
        this.config = config;
        this.channel = config.getBroadcastChannel();
        this.client = config.getRedissonClient();
    }

    @Override
    public CacheResp publish(CacheMessage cacheMessage) {
        try {
            if (Objects.nonNull(this.channel) && Objects.nonNull(cacheMessage)) {
                final byte[] msg = this.config.getValueEncoder().apply(cacheMessage);
                this.client.getTopic(this.channel).publish(msg);
                return CacheResp.SUCCESS_WITHOUT_MSG;
            }
            return CacheResp.FAIL_WITHOUT_MSG;
        } catch (Throwable e) {
            SquashedLogger.getLogger(logger).error(e.getMessage(), e);
            return new CacheResp(e);
        }
    }

    @Override
    public void startSubscribe() {
        lock.lock();
        try {
            if (this.subscribeId == 0 && Objects.nonNull(this.channel) && !this.channel.isEmpty()) {
                this.subscribeId =
                        this.client
                                .getTopic(this.channel)
                                .addListener(
                                        byte[].class,
                                        (channel, msg) ->
                                                processNotification(
                                                        msg, this.config.getValueDecoder()));
            }
        } finally {
            lock.unlock();
        }
    }

    public void close() {
        lock.lock();
        try {
            final int id;
            if ((id = this.subscribeId) > 0 && Objects.nonNull(this.channel)) {
                this.subscribeId = 0;
                try {
                    this.client.getTopic(this.channel).removeListener(id);
                } catch (Throwable ex) {
                    logger.warn("unsubscribe {} errors", this.channel, ex);
                }
            }
        } finally {
            lock.unlock();
        }
    }
}
