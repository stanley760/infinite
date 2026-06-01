package io.adana.infinite.framework.msg.kafka.core;

/**
 * Kafka 发送模式枚举
 * <p>
 * Kafka 特有的发送模式:
 * - SYNC: 同步发送,等待 broker 确认
 * - ASYNC: 异步发送,通过回调处理结果
 * - ONEWAY: 单向发送,不等待结果(最高吞吐)
 * - BATCH: 批量发送,使用 Kafka 原生批量 API
 * - TRANSACTIONAL: 事务发送,需要配合 @Transactional 使用
 * </p>
 *
 * @author stanley
 */
public enum KafkaSendMode {
    /**
     * 同步发送 - 等待 broker 确认返回 SendResult
     */
    SYNC,
    
    /**
     * 异步发送 - 立即返回 CompletableFuture,通过回调处理结果
     */
    ASYNC,
    
    /**
     * 单向发送 - 不等待任何确认,最高吞吐量但可能丢失消息
     */
    ONEWAY,
    
    /**
     * 批量发送 - 使用 Kafka 原生批量 API,提高吞吐量
     * 注意: payload 必须是 List 类型
     */
    BATCH,
    
    /**
     * 事务发送 - 在 Spring 事务中发送,保证与数据库操作的一致性
     * 需要配置 KafkaTransactionManager 并在方法上添加 @Transactional
     */
    TRANSACTIONAL
}
