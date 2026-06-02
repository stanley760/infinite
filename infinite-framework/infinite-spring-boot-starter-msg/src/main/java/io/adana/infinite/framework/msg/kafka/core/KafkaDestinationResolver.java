package io.adana.infinite.framework.msg.kafka.core;

import io.adana.infinite.framework.msg.kafka.config.KafkaEnhanceProperties;
import org.springframework.util.StringUtils;

public class KafkaDestinationResolver {

    private final KafkaEnhanceProperties properties;

    public KafkaDestinationResolver(KafkaEnhanceProperties properties) {
        this.properties = properties;
    }

    public String topic(String topic) {
        if (!StringUtils.hasText(topic)) {
            throw new IllegalArgumentException("topic must not be blank");
        }
        return appendEnvironment(topic);
    }

    /**
     * 获取消费者组
     *
     * @param consumerGroup 消费者组
     * @return  {@link java.lang.String}
     */
    public String consumerGroup(String consumerGroup) {
        if (!StringUtils.hasText(consumerGroup)) {
            throw new IllegalArgumentException("consumerGroup must not be blank");
        }
        return appendEnvironment(consumerGroup);
    }

    private String appendEnvironment(String value) {
        if (!properties.isEnabledIsolation()) {
            return value;
        }
        String environment = properties.getEnvironment();
        if (!StringUtils.hasText(environment)) {
            environment = "prod";
        }
        String suffix = "_" + environment;
        return value.endsWith(suffix) ? value : value + suffix;
    }
}
