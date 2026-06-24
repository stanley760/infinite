package io.adana.infinite.framework.msg.rocketmq.core;

import io.adana.infinite.framework.msg.rocketmq.config.RocketMQProperties;
import io.adana.infinite.framework.msg.rocketmq.constant.RocketMQConstant;
import org.springframework.util.StringUtils;

public class RocketMQDestinationResolver {

    private final RocketMQProperties properties;

    public RocketMQDestinationResolver(RocketMQProperties properties) {
        this.properties = properties;
    }

    public String destination(String topic, String tag) {
        String resolvedTopic = topic(topic);
        if (!StringUtils.hasText(tag)
                || RocketMQConstant.DEFAULT_TAG.equals(tag)
                || "*".equals(tag)) {
            return resolvedTopic;
        }
        return resolvedTopic + RocketMQConstant.DELIMITER + tag;
    }

    public String topic(String topic) {
        if (!StringUtils.hasText(topic)) {
            throw new IllegalArgumentException("topic must not be blank");
        }
        return appendEnvironment(topic);
    }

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
        String suffix = RocketMQConstant.UNDERLINE + environment;
        return value.endsWith(suffix) ? value : value + suffix;
    }
}
