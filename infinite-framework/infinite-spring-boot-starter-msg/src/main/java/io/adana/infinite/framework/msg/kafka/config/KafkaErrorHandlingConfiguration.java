package io.adana.infinite.framework.msg.kafka.config;

import io.adana.infinite.framework.msg.kafka.core.KafkaDestinationResolver;
import org.apache.kafka.common.TopicPartition;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

@AutoConfiguration(after = {KafkaAutoConfiguration.class, KafkaConfiguration.class})
@ConditionalOnClass({CommonErrorHandler.class, KafkaTemplate.class})
@ConditionalOnProperty(
        prefix = "infinite.kafka.enhance.retry",
        name = "enabled",
        havingValue = "true")
public class KafkaErrorHandlingConfiguration {

    @Bean
    @ConditionalOnBean({KafkaTemplate.class, KafkaDestinationResolver.class})
    @ConditionalOnMissingBean
    public CommonErrorHandler kafkaCommonErrorHandler(
            KafkaEnhanceProperties properties, KafkaTemplate<?, ?> kafkaTemplate) {
        DefaultErrorHandler errorHandler =
                properties.getDlt().isEnabled()
                        ? new DefaultErrorHandler(
                                deadLetterPublishingRecoverer(properties, kafkaTemplate),
                                backOff(properties.getRetry()))
                        : new DefaultErrorHandler(backOff(properties.getRetry()));
        errorHandler.setCommitRecovered(properties.getDlt().isEnabled());
        return errorHandler;
    }

    private DeadLetterPublishingRecoverer deadLetterPublishingRecoverer(
            KafkaEnhanceProperties properties, KafkaTemplate<?, ?> kafkaTemplate) {
        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(
                        kafkaTemplate,
                        (record, exception) -> {
                            String topic = record.topic() + properties.getDlt().getSuffix();
                            int partition =
                                    properties.getDlt().isSamePartition() ? record.partition() : -1;
                            return new TopicPartition(topic, partition);
                        });
        recoverer.setFailIfSendResultIsError(properties.getDlt().isFailIfSendResultIsError());
        return recoverer;
    }

    private ExponentialBackOffWithMaxRetries backOff(KafkaEnhanceProperties.Retry properties) {
        int maxRetries = Math.max(0, properties.getMaxAttempts() - 1);
        if (maxRetries == 0) {
            return new ExponentialBackOffWithMaxRetries(0);
        }
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(maxRetries);
        backOff.setInitialInterval(properties.getInitialInterval());
        backOff.setMultiplier(properties.getMultiplier());
        backOff.setMaxInterval(properties.getMaxInterval());
        return backOff;
    }
}
