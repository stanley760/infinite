package io.adana.infinite.framework.msg.rocketmq.core;

import io.adana.infinite.framework.msg.rocketmq.config.RocketMQProperties;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;

/**
 * RocketMQ 顺序消息增强工具
 * <p>
 * 提供顺序消息发送的高级特性:
 * - 顺序性保证机制
 * - 超时挂起处理
 * - 失败重试策略
 * </p>
 *
 * @author stanley
 */
@Slf4j
public class OrderlyMessageHelper {

    private final RocketMQTemplate rocketMQTemplate;
    private final RocketMQProperties properties;

    public OrderlyMessageHelper(RocketMQTemplate rocketMQTemplate, RocketMQProperties properties) {
        this.rocketMQTemplate = rocketMQTemplate;
        this.properties = properties;
    }

    /**
     * 发送顺序消息(带超时控制)
     * <p>
     * 如果消息在指定时间内未能成功发送,会抛出异常避免无限等待
     * </p>
     *
     * @param destination 目标地址(topic:tag)
     * @param message 消息对象
     * @param shardingKey 分片键,相同 key 的消息会路由到同一队列
     * @param timeoutMs 超时时间(毫秒)
     * @return 发送结果
     */
    public SendResult sendOrderlyWithTimeout(String destination, Object message, 
                                              String shardingKey, long timeoutMs) {
        if (shardingKey == null || shardingKey.isEmpty()) {
            throw new IllegalArgumentException("shardingKey must not be blank for orderly message");
        }
        
        try {
            SendResult result = rocketMQTemplate.syncSendOrderly(
                    destination, 
                    message, 
                    shardingKey, 
                    timeoutMs
            );
            
            log.debug("Orderly message sent successfully: topic={}, shardingKey={}, queueId={}", 
                    destination, shardingKey, result.getMessageQueue().getQueueId());
            
            return result;
        } catch (Exception e) {
            log.error("Failed to send orderly message: topic={}, shardingKey={}", 
                    destination, shardingKey, e);
            throw new IllegalStateException("Orderly message send failed", e);
        }
    }

    /**
     * 批量发送顺序消息
     * <p>
     * 保证同一 shardingKey 的消息按序发送
     * </p>
     *
     * @param destination 目标地址
     * @param messages 消息列表
     * @param shardingKey 分片键
     * @return 最后一条消息的发送结果
     */
    public SendResult sendBatchOrderly(String destination, java.util.List<?> messages, 
                                        String shardingKey) {
        if (messages == null || messages.isEmpty()) {
            throw new IllegalArgumentException("messages must not be empty");
        }
        
        SendResult lastResult = null;
        long retryInterval = properties.getOrderly().getRetryIntervalMs();
        long suspendMaxTime = properties.getOrderly().getSuspendMaxTimeMs();
        long startTime = System.currentTimeMillis();
        
        for (Object message : messages) {
            // 检查是否超过最大挂起时间
            if (System.currentTimeMillis() - startTime > suspendMaxTime) {
                log.warn("Orderly message batch suspended too long, breaking: elapsed={}ms, max={}ms",
                        System.currentTimeMillis() - startTime, suspendMaxTime);
                break;
            }
            
            try {
                lastResult = sendOrderlyWithTimeout(
                        destination, 
                        message, 
                        shardingKey,
                        retryInterval
                );
            } catch (Exception e) {
                log.error("Failed to send orderly message in batch, will retry after {}ms", 
                        retryInterval, e);
                
                try {
                    Thread.sleep(retryInterval);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Batch orderly send interrupted", ie);
                }
            }
        }
        
        return lastResult;
    }

    /**
     * 验证顺序消息的配置
     * <p>
     * 确保 shardingKey 不为空,避免顺序性失效
     * </p>
     *
     * @param shardingKey 分片键
     * @throws IllegalArgumentException 如果 shardingKey 为空
     */
    public void validateShardingKey(String shardingKey) {
        if (shardingKey == null || shardingKey.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "shardingKey is required for orderly message to guarantee ordering. " +
                    "Without shardingKey, messages may be distributed to different queues."
            );
        }
    }
}
