package io.adana.infinite.framework.msg.rocketmq.core;

/**
 * RocketMQ 发送模式枚举
 * <p>
 * RocketMQ 特有的发送模式:
 * - SYNC: 同步发送,等待 broker 确认
 * - ASYNC: 异步发送,通过回调处理结果
 * - ONEWAY: 单向发送,不等待结果(最高吞吐)
 * - ORDERLY: 顺序发送,保证单 shard 内有序
 * - ORDERLY_ASYNC: 顺序异步发送
 * - DELAY: 延迟消息,支持18个延迟级别
 * - BATCH: 批量发送,有大小限制需分批
 * - TRANSACTION: 事务消息,基于半消息机制
 * </p>
 *
 * @author stanley
 */
public enum SendMode {
    /**
     * 同步发送 - 等待 broker 确认返回 SendResult
     */
    SYNC,
    
    /**
     * 异步发送 - 立即返回,通过 SendCallback 处理结果
     */
    ASYNC,
    
    /**
     * 单向发送 - 不等待任何确认,最高吞吐量但可能丢失消息
     */
    ONEWAY,
    
    /**
     * 顺序发送 - 保证同一 shardingKey 的消息按序投递
     * 需要指定 shardingKey,RocketMQ 会将相同 key 的路由到同一队列
     */
    ORDERLY,
    
    /**
     * 顺序异步发送 - 顺序发送的异步版本
     */
    ORDERLY_ASYNC,
    
    /**
     * 延迟消息 - 支持18个预定义延迟级别
     * delayLevel: 1-18,分别对应不同的延迟时间
     * 例如: level 3 = 10秒, level 4 = 30秒
     */
    DELAY,
    
    /**
     * 批量发送 - 一次性发送多条消息
     * 注意: RocketMQ 批量消息有大小限制(默认4MB),需要分批发送
     */
    BATCH,
    
    /**
     * 事务消息 - 基于 RocketMQ 的半消息机制
     * 保证本地事务和消息发送的原子性
     * 需要实现 RocketMQLocalTransactionExecutor
     */
    TRANSACTION
}
