package io.adana.infinite.framework.msg.rocketmq.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * RocketMQ 增强功能配置属性
 * <p>
 * 配置前缀：rocketmq.enhance
 * </p>
 *
 * @author stanley
 * @version v1.0
 * @since 1.0.0
 **/
@Data
@ConfigurationProperties(prefix = "rocketmq.enhance")
public class RocketMQProperties {

    /**
     * 是否启用环境隔离
     * <p>true: 启用，自动在 topic 和 consumerGroup 后添加环境后缀</p>
     * <p>false: 不启用（默认）</p>
     */
    private boolean enabledIsolation = false;

    /**
     * 环境名称（可选）
     * <p>如果不配置，将自动从 spring.profiles.active 获取</p>
     * <p>如果 spring.profiles.active 也没有配置，则使用默认值 "prod"</p>
     * <p>建议优先使用 spring.profiles.active，只在需要特殊覆盖时配置此项</p>
     * <p>示例：</p>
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

    /**
     * 是否启用注解能力。
     */
    private boolean annotationEnabled = true;

    /**
     * 默认发送超时时间，单位毫秒。
     */
    private long defaultTimeout = 3000;

    /**
     * 兼容旧项目的自定义注解消费配置。
     * <p>新项目建议优先使用 RocketMQ 官方 @RocketMQMessageListener。</p>
     */
    private final Consumer consumer = new Consumer();

    @Data
    public static class Consumer {
        /**
         * 是否启用框架自定义 @RocketMQConsumer 消费注册。
         */
        private boolean enabled = false;
    }
}
