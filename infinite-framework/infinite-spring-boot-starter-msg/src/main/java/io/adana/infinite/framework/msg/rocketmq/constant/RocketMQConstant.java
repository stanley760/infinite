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

    // 消息状态常量
    String MESSAGE_STATUS_SUCCESS = "SUCCESS";
    String MESSAGE_STATUS_FAILED = "FAILED";
    String MESSAGE_STATUS_PROCESSING = "PROCESSING";

    // 消息优先级常量
    int FIVE_SECOND = 5;


    // 重试前缀常量
    String RETRY_PREFIX = "retry_";

    // 消息头常量
    String HEADER_KEY_MESSAGE_ID = "messageId";
    String HEADER_KEY_MESSAGE_TYPE = "messageType";
    String HEADER_KEY_MESSAGE_PRIORITY = "messagePriority";

    // 其他常量
    String DEFAULT_TOPIC = "default_topic";
    String DEFAULT_TAG = "default_tag";

}
