package io.adana.infinite.framework.cache.lettuce.manager;

import io.adana.infinite.framework.cache.core.domain.response.CacheResp;
import io.adana.infinite.framework.cache.core.domain.response.CacheRespCode;
import io.adana.infinite.framework.cache.core.domain.response.DataResp;
import io.adana.infinite.framework.cache.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.core.executor.CacheExecutor;
import io.adana.infinite.framework.cache.core.manager.BroadcastManager;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.core.support.SquashedLogger;
import io.adana.infinite.framework.cache.core.support.message.CacheMessage;
import io.adana.infinite.framework.cache.lettuce.cache.LettuceRedisCacheConfig;
import io.lettuce.core.RedisFuture;
import io.lettuce.core.api.async.BaseRedisAsyncCommands;
import io.lettuce.core.pubsub.RedisPubSubAdapter;
import io.lettuce.core.pubsub.RedisPubSubListener;
import io.lettuce.core.pubsub.api.async.RedisPubSubAsyncCommands;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2026/01/05 16:02
 */
@SuppressWarnings("unchecked")
public class LettuceRedisBroadcastManager<K, V> extends BroadcastManager<K, V> {
    private final Logger log = LoggerFactory.getLogger(this.getClass().getName());

    private final LettuceRedisCacheConfig<K, V> config;

    private final byte[] channel;
    private final LettuceRedisConnectionManager<K, V> connectionManager;
    private final BaseRedisAsyncCommands<K, V> asyncCommands;
    private volatile boolean subscribeThreadStarted;
    private volatile RedisPubSubAdapter<byte[], byte[]> redisPubSubAdapter;
    private final ReentrantLock reentrantLock = new ReentrantLock();

    public LettuceRedisBroadcastManager(
            CacheManager<K, V> cacheManager, LettuceRedisCacheConfig<K, V> config) {
        super(cacheManager);
        checkConfig(config);
        if (config.getPubSubConnection() == null) {
            throw new CacheConfigException("pubSubConnection is null");
        }
        this.config = config;
        this.channel = config.getBroadcastChannel().getBytes(StandardCharsets.UTF_8);
        this.connectionManager = config.getManager();
        this.connectionManager.init(config.getRedisClient(), config.getConnection());
        this.asyncCommands =
                (BaseRedisAsyncCommands<K, V>)
                        connectionManager.asyncCommands(config.getRedisClient());
    }

    @Override
    public CacheResp publish(CacheMessage cacheMessage) {
        try {
            byte[] value = config.getValueEncoder().apply(cacheMessage);
            RedisFuture<Long> future = asyncCommands.publish((K) channel, (V) value);
            return new CacheResp(
                    future.handle(
                            (rt, ex) -> {
                                if (ex != null) {
                                    CacheExecutor.defaultExecutor()
                                            .execute(
                                                    () ->
                                                            SquashedLogger.getLogger(log)
                                                                    .error(
                                                                            "cache publish error",
                                                                            ex));
                                    return new DataResp(ex);
                                } else {
                                    return new DataResp(CacheRespCode.SUCCESS, null, null);
                                }
                            }));
        } catch (Exception ex) {
            SquashedLogger.getLogger(log).error("jetcache publish error", ex);
            return new CacheResp(ex);
        }
    }

    @Override
    public void startSubscribe() {
        reentrantLock.lock();
        try {
            if (subscribeThreadStarted) {
                throw new IllegalStateException("startSubscribe has invoked");
            }
            this.redisPubSubAdapter =
                    new RedisPubSubAdapter<>() {
                        @Override
                        public void message(byte[] channel, byte[] message) {
                            CacheExecutor.defaultExecutor()
                                    .execute(
                                            () ->
                                                    processNotification(
                                                            message, config.getValueDecoder()));
                        }
                    };
            config.getPubSubConnection()
                    .addListener((RedisPubSubListener<K, V>) this.redisPubSubAdapter);
            RedisPubSubAsyncCommands<K, V> asyncCommands = config.getPubSubConnection().async();
            asyncCommands.subscribe((K) channel);
            this.subscribeThreadStarted = true;
        } finally {
            reentrantLock.unlock();
        }
    }

    @Override
    public void close() throws Exception {
        config.getPubSubConnection()
                .removeListener((RedisPubSubListener<K, V>) this.redisPubSubAdapter);
        config.getPubSubConnection().close();
    }
}
