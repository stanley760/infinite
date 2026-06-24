package io.adana.infinite.framework.cache.jedis.manager;

import io.adana.infinite.framework.cache.core.domain.response.CacheResp;
import io.adana.infinite.framework.cache.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.core.manager.BroadcastManager;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.core.support.message.CacheMessage;
import io.adana.infinite.framework.cache.jedis.cache.JedisCache;
import io.adana.infinite.framework.cache.jedis.cache.JedisCacheConfig;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import lombok.extern.slf4j.Slf4j;
import redis.clients.jedis.BinaryJedisPubSub;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.UnifiedJedis;

/**
 * @author stanley
 * @description:
 * @date 2025-06-13 14:18
 * @version 1.0
 */
@Slf4j
public class JedisBroadcastManager<K, V> extends BroadcastManager<K, V> {

    private final byte[] channel;
    private final String channelStr;
    private final JedisCacheConfig<K, V> config;

    private volatile CacheMessagePubSub cacheMessagePubSub;

    private final AtomicBoolean closed = new AtomicBoolean(false);

    private final AtomicBoolean subscribed = new AtomicBoolean(false);

    private volatile boolean subscribeThreadStarted = false;

    private final ReentrantLock reentrantLock = new ReentrantLock();

    public JedisBroadcastManager(CacheManager<K, V> cacheManager, JedisCacheConfig<K, V> config) {
        super(cacheManager);
        this.channelStr = config.getBroadcastChannel();
        this.channel = channelStr.getBytes(StandardCharsets.UTF_8);
        this.config = config;

        validateConfig(config);
    }

    private void validateConfig(JedisCacheConfig<K, V> config) {
        checkConfig(config);

        boolean hasJedis = config.getJedis() != null;
        boolean hasJedisPool = config.getJedisPool() != null;

        if (!hasJedis && !hasJedisPool) {
            throw new CacheConfigException("Either jedis or jedisPool must be configured");
        }
        if (hasJedis && hasJedisPool) {
            throw new CacheConfigException("'jedis' and 'jedisPool' cannot be set simultaneously");
        }
    }

    @Override
    public CacheResp publish(CacheMessage message) {
        Object jedisObj = null;
        try {
            jedisObj = writeCommands();
            byte[] value = config.getValueEncoder().apply(message);
            executeJedisPublish(jedisObj, channel, value);
            return CacheResp.SUCCESS_WITHOUT_MSG;
        } catch (Exception ex) {
            log.error("cache publish error", ex);
            return new CacheResp(ex);
        } finally {
            closeJedisConnection(jedisObj);
        }
    }

    private void executeJedisPublish(Object jedisConnection, byte[] channel, byte[] message) {
        if (jedisConnection instanceof Jedis jedis) {
            jedis.publish(channel, message);
        } else if (jedisConnection instanceof UnifiedJedis unifiedJedis) {
            unifiedJedis.publish(channel, message);
        } else {
            throw new IllegalStateException(
                    "Unsupported jedis connection type: " + jedisConnection.getClass());
        }
    }

    private void executeSubscribe() throws InterruptedException {
        Object jedisConnection = null;
        try {
            jedisConnection = writeCommands();
            subscribed.set(true);

            executeJedisSubscribe(jedisConnection, cacheMessagePubSub, channel);
        } finally {
            subscribed.set(false);
            closeJedisConnection(jedisConnection);
        }
    }

    private void closeJedisConnection(Object jedisConnection) {
        if (jedisConnection != null) {
            JedisCache.closeJedis(jedisConnection);
        }
    }

    private void executeJedisSubscribe(
            Object jedisConnection, CacheMessagePubSub pubSub, byte[] channel) {
        if (jedisConnection instanceof Jedis jedis) {
            jedis.subscribe(pubSub, channel);
        } else if (jedisConnection instanceof UnifiedJedis unifiedJedis) {
            unifiedJedis.subscribe(pubSub, channel);
        } else {
            throw new IllegalStateException(
                    "Unsupported jedis connection type: " + jedisConnection.getClass());
        }
    }

    private Object writeCommands() {
        return Objects.requireNonNullElse(config.getJedis(), config.getJedisPool().getResource());
    }

    @Override
    public void startSubscribe() {
        reentrantLock.lock();
        try {
            if (subscribeThreadStarted) {
                throw new IllegalStateException("subscribe thread is started");
            }
            this.cacheMessagePubSub = new CacheMessagePubSub();
            Thread subThread = new Thread(this::runSubThread, "Sub_" + channelStr);
            subThread.setDaemon(true);
            subThread.start();
            this.subscribeThreadStarted = true;
            log.info("Started subscribe thread for channel: {}", channelStr);
        } finally {
            reentrantLock.unlock();
        }
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return; // 已经关闭
        }
        reentrantLock.lock();
        try {
            if (subscribed.get() && cacheMessagePubSub != null) {
                safeUnsubscribe();
            }
            log.info("jedisBroadcastManager closed for channel: {}", channelStr);
        } finally {
            reentrantLock.unlock();
        }
    }

    private void safeUnsubscribe() {
        try {
            cacheMessagePubSub.unsubscribe(channel);
        } catch (Exception e) {
            log.warn("Failed to unsubscribe from channel {}", channelStr, e);
        }
    }

    private void runSubThread() {
        while (!closed.get()) {

            try {
                executeSubscribe();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.info("Subscribe thread interrupted for channel: {}", channelStr);
                break;
            } catch (Exception e) {
                log.error("run jedis subscribe thread error: ", e);
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    class CacheMessagePubSub extends BinaryJedisPubSub {

        @Override
        public void onMessage(byte[] channel, byte[] message) {
            processNotification(message, config.getValueDecoder());
        }
    }
}
