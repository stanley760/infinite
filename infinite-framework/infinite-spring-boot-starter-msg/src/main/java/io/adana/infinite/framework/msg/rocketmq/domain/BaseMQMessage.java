package io.adana.infinite.framework.msg.rocketmq.domain;

import io.adana.infinite.framework.msg.rocketmq.Utils.TraceIdUtil;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/12/05 00:22
 **/
@Data
public abstract class BaseMQMessage {
    /**
     * 业务键，用于RocketMQ控制台查看消费情况
     */
    protected String key;
    /**
     * 发送消息来源，用于排查问题
     */
    protected String source = "";
    /**
     * 发送时间
     */
    protected LocalDateTime sendTime = LocalDateTime.now();
    /**
     * 跟踪id，用于slf4j等日志记录跟踪id，方便查询业务链
     */
    protected String traceId = TraceIdUtil.getTraceId();
    /**
     * 重试次数，用于判断重试次数，超过重试次数发送异常警告
     */
    protected Integer retryTimes = 0;
}

