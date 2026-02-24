package io.adana.infinite.framework.msg.rocketmq.validator;

import io.adana.infinite.framework.msg.rocketmq.constant.RocketMQConstant;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.common.message.MessageExt;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 消息类型校验器
 * <p>
 * 根据不同的消息类型进行数据校验和配置
 * </p>
 *
 * @author stanley
 * @version v1.0
 * @since 1.0.0
 */
@Slf4j
public class MessageTypeValidator {

    /**
     * 校验消息类型是否有效
     *
     * @param messageType 消息类型
     * @return true: 有效, false: 无效
     */
    public static boolean isValidMessageType(String messageType) {
        if (messageType == null || messageType.trim().isEmpty()) {
            return false;
        }

        return RocketMQConstant.MESSAGE_TYPE_TEXT.equals(messageType)
                || RocketMQConstant.MESSAGE_TYPE_JSON.equals(messageType)
                || RocketMQConstant.MESSAGE_TYPE_BINARY.equals(messageType);
    }

    /**
     * 校验消息内容是否符合指定的消息类型
     *
     * @param messageType 消息类型
     * @param msgExt      RocketMQ 原始消息
     * @return true: 校验通过, false: 校验失败
     */
    public static boolean validateMessage(String messageType, MessageExt msgExt) {
        if (messageType == null) {
            messageType = RocketMQConstant.MESSAGE_TYPE_JSON; // 默认使用 JSON
        }

        return switch (messageType) {
            case RocketMQConstant.MESSAGE_TYPE_TEXT -> validateTextMessage(msgExt);
            case RocketMQConstant.MESSAGE_TYPE_JSON -> validateJsonMessage(msgExt);
            case RocketMQConstant.MESSAGE_TYPE_BINARY -> validateBinaryMessage(msgExt);
            default -> {
                log.warn("未知的消息类型: {}, 使用默认 JSON 校验", messageType);
                yield validateJsonMessage(msgExt);
            }
        };
    }

    /**
     * 校验文本消息
     *
     * @param msgExt RocketMQ 原始消息
     * @return true: 校验通过, false: 校验失败
     */
    private static boolean validateTextMessage(MessageExt msgExt) {
        if (msgExt.getBody() == null || msgExt.getBody().length == 0) {
            log.error("文本消息体为空, msgId: {}", msgExt.getMsgId());
            return false;
        }

        // 文本消息应该只包含可打印的 ASCII 字符或 UTF-8 字符
        try {
            String content = new String(msgExt.getBody(), StandardCharsets.UTF_8);
            if (content.trim().isEmpty()) {
                log.error("文本消息内容为空, msgId: {}", msgExt.getMsgId());
                return false;
            }

            log.debug("文本消息校验通过, msgId: {}, 长度: {}", msgExt.getMsgId(), content.length());
            return true;

        } catch (Exception e) {
            log.error("文本消息 UTF-8 解码失败, msgId: {}", msgExt.getMsgId(), e);
            return false;
        }
    }

    /**
     * 校验 JSON 消息
     *
     * @param msgExt RocketMQ 原始消息
     * @return true: 校验通过, false: 校验失败
     */
    private static boolean validateJsonMessage(MessageExt msgExt) {
        if (msgExt.getBody() == null || msgExt.getBody().length == 0) {
            log.error("JSON 消息体为空, msgId: {}", msgExt.getMsgId());
            return false;
        }

        try {
            String content = new String(msgExt.getBody(), StandardCharsets.UTF_8);

            // 基本的 JSON 格式校验
            if (content.trim().isEmpty()) {
                log.error("JSON 消息内容为空, msgId: {}", msgExt.getMsgId());
                return false;
            }

            // 检查是否以 { 或 [ 开头（对象或数组）
            String trimmed = content.trim();
            if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) {
                log.error("JSON 消息格式错误，必须以 {{ 或 [ 开头, msgId: {}, content: {}",
                        msgExt.getMsgId(), content.substring(0, Math.min(100, content.length())));
                return false;
            }

            log.debug("JSON 消息校验通过, msgId: {}, 长度: {}", msgExt.getMsgId(), content.length());
            return true;

        } catch (Exception e) {
            log.error("JSON 消息校验失败, msgId: {}", msgExt.getMsgId(), e);
            return false;
        }
    }

    /**
     * 校验二进制消息
     *
     * @param msgExt RocketMQ 原始消息
     * @return true: 校验通过, false: 校验失败
     */
    private static boolean validateBinaryMessage(MessageExt msgExt) {
        if (msgExt.getBody() == null || msgExt.getBody().length == 0) {
            log.error("二进制消息体为空, msgId: {}", msgExt.getMsgId());
            return false;
        }

        // 二进制消息的基本校验：检查大小
        int maxBinarySize = 4 * 1024 * 1024; // 4MB
        if (msgExt.getBody().length > maxBinarySize) {
            log.error("二进制消息体过大: {} bytes, 最大允许: {} bytes, msgId: {}",
                    msgExt.getBody().length, maxBinarySize, msgExt.getMsgId());
            return false;
        }

        log.debug("二进制消息校验通过, msgId: {}, 大小: {} bytes",
                msgExt.getMsgId(), msgExt.getBody().length);
        return true;
    }

    /**
     * 获取消息体的字符串内容
     *
     * @param messageType 消息类型
     * @param msgExt      RocketMQ 原始消息
     * @return 消息内容
     */
    public static String getMessageBody(String messageType, MessageExt msgExt) {
        if (msgExt.getBody() == null) {
            return "";
        }

        if ((messageType != null ? messageType : RocketMQConstant.MESSAGE_TYPE_JSON).equals(RocketMQConstant.MESSAGE_TYPE_BINARY)) {
            // 二进制消息返回 Base64 编码的字符串
            return Base64.getEncoder().encodeToString(msgExt.getBody());
        }
        try {
            return new String(msgExt.getBody(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("消息体解码失败, msgId: {}", msgExt.getMsgId(), e);
            return "";
        }
    }

    /**
     * 校验并规范化 topic 和 tag
     *
     * @param topic 原始 topic
     * @param tag   原始 tag
     * @return [规范化的 topic, 规范化的 tag]
     */
    public static String[] normalizeTopicAndTag(String topic, String tag) {
        String normalizedTopic = topic;
        String normalizedTag = tag;

        // 如果 topic 为空或 null，使用默认值
        if (normalizedTopic == null || normalizedTopic.trim().isEmpty()) {
            log.warn("Topic 为空，使用默认值: {}", RocketMQConstant.DEFAULT_TOPIC);
            normalizedTopic = RocketMQConstant.DEFAULT_TOPIC;
        }

        // 如果 tag 为空或 null，使用默认值
        if (normalizedTag == null || normalizedTag.trim().isEmpty()) {
            log.warn("Tag 为空，使用默认值: {}", RocketMQConstant.DEFAULT_TAG);
            normalizedTag = RocketMQConstant.DEFAULT_TAG;
        }

        return new String[]{normalizedTopic, normalizedTag};
    }
}
