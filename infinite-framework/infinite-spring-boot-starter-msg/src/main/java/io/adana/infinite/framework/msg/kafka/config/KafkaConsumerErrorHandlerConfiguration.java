package io.adana.infinite.framework.msg.kafka.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;

/**
 * Kafka 消费者错误处理配置
 *
 * <p>提供基于 Spring Kafka 官方 CommonErrorHandler 的重试和 DLT 能力
 *
 * @author stanley
 */
@Slf4j
@Configuration
@ConditionalOnProperty(
        prefix = "infinite.kafka.enhance.retry",
        name = "enabled",
        havingValue = "true")
public class KafkaConsumerErrorHandlerConfiguration {

    private final KafkaEnhanceProperties properties;

    public KafkaConsumerErrorHandlerConfiguration(KafkaEnhanceProperties properties) {
        this.properties = properties;
    }

    /**
     * 配置默认的错误处理器
     *
     * <p>当没有业务自定义 CommonErrorHandler 时,使用此默认实现 支持指数退避重试和死信队列
     */
    @Bean
    @ConditionalOnProperty(
            prefix = "infinite.kafka.enhance.dlt",
            name = "enabled",
            havingValue = "true")
    public CommonErrorHandler kafkaCommonErrorHandler(
            KafkaOperations<Object, Object> kafkaTemplate) {

        KafkaEnhanceProperties.Retry retry = properties.getRetry();
        KafkaEnhanceProperties.Dlt dlt = properties.getDlt();

        // 配置指数退避策略
        ExponentialBackOff backOff =
                new ExponentialBackOff(retry.getInitialInterval(), retry.getMultiplier());
        backOff.setMaxElapsedTime(retry.getMaxInterval());
        backOff.setMaxAttempts(retry.getMaxAttempts());

        // 创建死信发布器 - 使用简化的构造函数
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate);

        // 创建默认错误处理器
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, backOff);

        log.info(
                "Kafka error handler configured: maxAttempts={}, initialInterval={}, multiplier={}, dltEnabled={}",
                retry.getMaxAttempts(),
                retry.getInitialInterval(),
                retry.getMultiplier(),
                dlt.isEnabled());

        return errorHandler;
    }
}
