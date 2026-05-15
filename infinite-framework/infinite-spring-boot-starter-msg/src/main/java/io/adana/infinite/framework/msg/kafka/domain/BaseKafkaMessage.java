package io.adana.infinite.framework.msg.kafka.domain;

import io.adana.infinite.framework.common.utils.TraceUtils;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public abstract class BaseKafkaMessage {

    /**
     * Kafka record key. Records with the same key are routed to the same partition.
     */
    protected String key;

    /**
     * Producer service or module name.
     */
    protected String source = "";

    /**
     * Logical send time.
     */
    protected LocalDateTime sendTime = LocalDateTime.now();

    /**
     * Trace id propagated through Kafka headers.
     */
    protected String traceId = TraceUtils.getTraceId();
}
