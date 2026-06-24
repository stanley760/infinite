/** Created on 2022/07/15. */
package io.adana.infinite.framework.cache.springdata.manage;

import io.adana.infinite.framework.cache.core.domain.response.CacheResp;
import io.adana.infinite.framework.cache.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.core.manager.BroadcastManager;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.core.support.SquashedLogger;
import io.adana.infinite.framework.cache.core.support.message.CacheMessage;
import io.adana.infinite.framework.cache.springdata.config.RedisSpringDataCacheConfig;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.Topic;

/**
 * @author stanley
 * @description:
 * @date 2025-06-13 14:18
 * @version 1.0
 */
public class SpringDataBroadcastManager<K, V> extends BroadcastManager<K, V> {

    private static final Logger logger = LoggerFactory.getLogger(SpringDataBroadcastManager.class);

    private final RedisSpringDataCacheConfig<K, V> config;
    private final MessageListener listener = this::onMessage;
    private final byte[] channel;
    private volatile RedisMessageListenerContainer listenerContainer;

    private final ReentrantLock reentrantLock = new ReentrantLock();

    public SpringDataBroadcastManager(
            CacheManager<K, V> cacheManager, RedisSpringDataCacheConfig<K, V> config) {
        super(cacheManager);
        this.config = config;
        validateConfig(config);
        this.channel = config.getBroadcastChannel().getBytes(StandardCharsets.UTF_8);
    }

    private void validateConfig(RedisSpringDataCacheConfig<K, V> config) {
        checkConfig(config);
        if (config.getConnectionFactory() == null) {
            throw new CacheConfigException("connectionFactory is required");
        }
    }

    @Override
    public CacheResp publish(CacheMessage cacheMessage) {
        RedisConnection con = null;
        try {
            con = config.getConnectionFactory().getConnection();
            byte[] body = config.getValueEncoder().apply(cacheMessage);
            con.publish(channel, body);
            return CacheResp.SUCCESS_WITHOUT_MSG;
        } catch (Exception ex) {
            SquashedLogger.getLogger(logger).error("jetcache publish error", ex);
            return new CacheResp(ex);
        } finally {
            if (con != null) {
                try {
                    con.close();
                } catch (Exception e) {
                    SquashedLogger.getLogger(logger).error("RedisConnection close fail", e);
                }
            }
        }
    }

    @Override
    public void startSubscribe() {
        reentrantLock.lock();
        try {
            if (this.listenerContainer != null) {
                throw new IllegalStateException("subscribe thread is started");
            }
            Topic topic = new ChannelTopic(config.getBroadcastChannel());
            if (config.getListenerContainer() == null) {
                RedisMessageListenerContainer c = new RedisMessageListenerContainer();
                c.setConnectionFactory(config.getConnectionFactory());
                c.afterPropertiesSet();
                c.start();
                this.listenerContainer = c;
                logger.info("create RedisMessageListenerContainer instance");
            } else {
                this.listenerContainer = config.getListenerContainer();
            }
            this.listenerContainer.addMessageListener(listener, topic);
            logger.info(
                    "subscribe jetcache invalidate notification. channel={}",
                    config.getBroadcastChannel());
        } finally {
            reentrantLock.unlock();
        }
    }

    private void onMessage(Message message, byte[] pattern) {
        processNotification(message.getBody(), config.getValueDecoder());
    }

    @Override
    public void close() throws Exception {
        reentrantLock.lock();
        try {
            if (this.listenerContainer != null) {
                this.listenerContainer.removeMessageListener(listener);
                if (this.config.getListenerContainer() == null) {
                    this.listenerContainer.destroy();
                }
            }
            this.listenerContainer = null;
        } finally {
            reentrantLock.unlock();
        }
    }
}
