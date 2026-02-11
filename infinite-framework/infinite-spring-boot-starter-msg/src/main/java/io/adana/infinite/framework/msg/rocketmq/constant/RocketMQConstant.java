package io.adana.infinite.framework.msg.rocketmq.constant;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/12/05 00:27
 **/
public interface RocketMQConstant {
    /**
     * 分隔符
     */
    String DELIMITER = ":";

    String UNDERLINE = "_";
    /**
     * 跟踪id
     */
    String TRACE_ID = "TRACE_ID";

    // 消息类型常量
    String MESSAGE_TYPE_TEXT = "TEXT";
    String MESSAGE_TYPE_JSON = "JSON";
    String MESSAGE_TYPE_BINARY = "BINARY";

    // 消息优先级常量
    int FIVE_SECOND = 5;


    // 重试前缀常量
    String RETRY_PREFIX = "retry_";

    // 其他常量
    String DEFAULT_TOPIC = "default_topic";
    String DEFAULT_TAG = "default_tag";

}
