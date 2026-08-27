package io.adana.infinite.framework.msg.rocketmq.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * RocketMQ 增强功能配置属性
 *
 * <p>配置前缀：infinite.rocketmq.enhance
 *
 * @author stanley
 * @version v1.0
 * @since 1.0.0
 */
@Data
@ConfigurationProperties(prefix = "infinite.rocketmq.enhance")
public class RocketMQProperties {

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
     *
     * <p>如果 spring.profiles.active 也没有配置，则使用默认值 "prod"
     *
     * <p>建议优先使用 spring.profiles.active，只在需要特殊覆盖时配置此项
     *
     * <p>示例：
     *
     * <pre>
     * # 方式1：使用 spring.profiles.active（推荐）
     * spring:
     *   profiles:
     *     active: dev
     *
     * # 方式2：显式配置（会覆盖 spring.profiles.active）
     * rocketmq:
     *   enhance:
     *     environment: test
     * </pre>
     */
    private String environment;

    /** 是否启用注解能力。 */
    private boolean annotationEnabled = true;

    /** 默认发送超时时间，单位毫秒。 */
    private long defaultTimeout = 3000;

    /** 顺序消息配置 */
    private final Orderly orderly = new Orderly();

    @Data
    public static class Orderly {
        /**
         * 顺序消息重试间隔(毫秒)
         *
         * <p>顺序消息消费失败后的重试间隔
         *
         * <p>默认: 1000ms
         */
        private long retryIntervalMs = 1000;

        /**
         * 顺序消息挂起最大时间(毫秒)
         *
         * <p>超过此时间后,消息会被跳过,避免阻塞其他消息
         *
         * <p>默认: 60000 (60秒)
         */
        private long suspendMaxTimeMs = 60000;
    }
}
