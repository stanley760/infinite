package io.adana.infinite.framework.msg.kafka.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Kafka 增强功能配置属性
 *
 * <p>配置前缀：infinite.kafka.enhance
 *
 * @author stanley
 */
@Data
@ConfigurationProperties(prefix = "infinite.kafka.enhance")
public class KafkaEnhanceProperties {

    /**
     * 是否启用环境隔离
     *
     * <p>true: 启用，自动在 topic 和 consumerGroup 后添加环境后缀
     *
     * <p>false: 不启用（默认）
     */
    private boolean enabledIsolation = false;

    /**
     * 环境名称（可选）
     *
     * <p>如果不配置，将自动从 spring.profiles.active 获取
     */
    private String environment;

    /** 是否启用注解能力 */
    private boolean annotationEnabled = true;

    /** 默认发送超时时间，单位毫秒 */
    private long defaultTimeout = 3000;

    /**
     * 重试配置 - 消费者端重试
     *
     * <p>注意: 这是 Spring Kafka 的 DefaultErrorHandler 配置
     */
    private final Retry retry = new Retry();

    /**
     * 死信队列(DLT)配置
     *
     * <p>重试耗尽的消息会发送到 DLT topic
     */
    private final Dlt dlt = new Dlt();

    /**
     * 事务配置
     *
     * <p>Kafka 事务相关配置
     */
    private final Transaction transaction = new Transaction();

    @Data
    public static class Retry {
        /** 是否启用重试 */
        private boolean enabled = false;

        /** 最大重试次数(不包括首次尝试) */
        private int maxAttempts = 3;

        /** 初始重试间隔(毫秒) */
        private long initialInterval = 1000;

        /** 重试间隔倍数(指数退避) */
        private double multiplier = 2.0;

        /** 最大重试间隔(毫秒) */
        private long maxInterval = 10000;
    }

    @Data
    public static class Dlt {
        /** 是否启用死信队列 */
        private boolean enabled = false;

        /** DLT topic 后缀 例如: order-topic.DLT */
        private String suffix = ".DLT";

        /** 是否发送到相同 partition */
        private boolean samePartition = true;

        /** 如果 DLT 发送失败是否抛出异常 */
        private boolean failIfSendResultIsError = true;
    }

    @Data
    public static class Batch {
        /**
         * 批量大小(字节)
         *
         * <p>Kafka 客户端会将消息批处理到此大小后发送
         *
         * <p>默认: 16384 (16KB)
         */
        private int size = 16384;

        /**
         * linger.ms - 等待更多消息加入批次的时间(毫秒)
         *
         * <p>增加此值可以提高吞吐量但会增加延迟
         *
         * <p>默认: 0 (立即发送)
         */
        private long lingerMs = 0;
    }

    @Data
    public static class Transaction {
        /** 是否启用事务支持 */
        private boolean enabled = false;

        /**
         * 默认事务 ID 前缀
         *
         * <p>实际事务 ID = prefix + instanceId
         */
        private String transactionalIdPrefix = "kafka-tx-";

        /**
         * 事务超时时间(毫秒)
         *
         * <p>超过此时间的事务会被 broker 中止
         *
         * <p>默认: 60000 (60秒)
         */
        private long transactionTimeoutMs = 60000;
    }
}
