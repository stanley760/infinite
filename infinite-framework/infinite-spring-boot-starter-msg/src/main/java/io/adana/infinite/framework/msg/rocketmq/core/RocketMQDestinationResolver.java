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
        String resolvedTopic = applyEnvironment(topic);
        if (!StringUtils.hasText(tag) || RocketMQConstant.DEFAULT_TAG.equals(tag) || "*".equals(tag)) {
            return resolvedTopic;
        }
        return resolvedTopic + RocketMQConstant.DELIMITER + tag;
    }

    public String topic(String topic) {
        return applyEnvironment(topic);
    }

    public String consumerGroup(String consumerGroup) {
        if (properties.isEnabledIsolation() && StringUtils.hasText(properties.getEnvironment())) {
            return consumerGroup + RocketMQConstant.UNDERLINE + properties.getEnvironment();
        }
        return consumerGroup;
    }

    private String applyEnvironment(String value) {
        if (properties.isEnabledIsolation() && StringUtils.hasText(properties.getEnvironment())) {
            return value + RocketMQConstant.UNDERLINE + properties.getEnvironment();
        }
        return value;
    }
}
