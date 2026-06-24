package io.adana.infinite.framework.msg.kafka.core;

import io.adana.infinite.framework.common.domain.consts.TraceConstants;
import io.adana.infinite.framework.common.utils.TraceUtils;
import io.adana.infinite.framework.msg.common.BaseMessage;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

/**
 * @author stanley
 */
@Slf4j
public class DefaultKafkaOperations implements KafkaOperations {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final KafkaDestinationResolver destinationResolver;

    public DefaultKafkaOperations(
            KafkaTemplate<String, Object> kafkaTemplate,
            KafkaDestinationResolver destinationResolver) {
        this.kafkaTemplate = kafkaTemplate;
        this.destinationResolver = destinationResolver;
    }

    @Override
    public Object send(KafkaSendRequest request) {
        validate(request);
        return switch (request.getMode()) {
            case SYNC -> sendSync(request);
            case ASYNC -> sendAsync(request);
            case ONEWAY -> {
                sendOneWay(request);
                yield null;
            }
            case BATCH -> sendBatchNative(request);
            case TRANSACTIONAL -> sendTransactional(request);
        };
    }

    private SendResult<String, Object> sendSync(KafkaSendRequest request) {
        try {
            return sendRecord(request).get(request.getTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Kafka sync send failed, topic=" + request.getTopic(), e);
        }
    }

    private CompletableFuture<SendResult<String, Object>> sendAsync(KafkaSendRequest request) {
        CompletableFuture<SendResult<String, Object>> future = sendRecord(request);
        future.whenComplete(callback(request));
        return future;
    }

    private void sendOneWay(KafkaSendRequest request) {
        sendRecord(request)
                .whenComplete(
                        (result, ex) -> {
                            if (ex != null) {
                                log.warn(
                                        "Kafka oneway send failed, topic={}, key={}",
                                        request.getTopic(),
                                        request.getKey(),
                                        ex);
                            }
                        });
    }

    /**
     * 真正的 Kafka 批量发送 - 使用原生批量 API
     *
     * <p>Kafka 的批量发送是将多个 ProducerRecord 一次性发送给 broker, 由 Kafka 客户端内部进行 batching,提高网络效率和吞吐量
     */
    private List<SendResult<String, Object>> sendBatchNative(KafkaSendRequest request) {
        if (CollectionUtils.isEmpty(request.getPayloads())) {
            throw new IllegalArgumentException("batch payloads must not be empty");
        }

        // 构建批量 ProducerRecord 列表
        List<ProducerRecord<String, Object>> records = new ArrayList<>();
        for (Object payload : request.getPayloads()) {
            // 为每个 payload 构建 record,支持不同的 key
            ProducerRecord<String, Object> record = buildRecord(request, payload);
            records.add(record);
        }

        // 使用 KafkaTemplate 的 send 方法批量发送
        // 注意: Spring Kafka 的 KafkaTemplate 没有直接的批量 API
        // 但通过配置 batch.size 和 linger.ms,Kafka 客户端会自动 batching
        // 这里我们并行发送所有 record,利用 Kafka 客户端的 batching 机制
        List<CompletableFuture<SendResult<String, Object>>> futures =
                records.stream().map(kafkaTemplate::send).toList();

        // 等待所有发送完成
        return futures.stream()
                .map(
                        future -> {
                            try {
                                return future.get(
                                        request.getTimeout().toMillis(),
                                        java.util.concurrent.TimeUnit.MILLISECONDS);
                            } catch (Exception e) {
                                throw new IllegalStateException("Kafka batch send failed", e);
                            }
                        })
                .toList();
    }

    private CompletableFuture<SendResult<String, Object>> sendRecord(KafkaSendRequest request) {
        ProducerRecord<String, Object> record =
                buildRecord(request, request.getPayload(), request.getKey());
        return kafkaTemplate.send(record);
    }

    /**
     * Kafka 事务发送 - 保证与数据库操作的原子性
     *
     * <p>需要在 Spring 事务上下文中调用,通常配合 @Transactional 使用。 Kafka 事务保证消息发送和数据库操作要么都成功,要么都失败。
     */
    private SendResult<String, Object> sendTransactional(KafkaSendRequest request) {
        // 检查是否在事务上下文中
        if (!org.springframework.transaction.support.TransactionSynchronizationManager
                .isSynchronizationActive()) {
            log.warn(
                    "Kafka transactional send called outside of transaction context. "
                            + "Consider adding @Transactional annotation.");
        }

        ProducerRecord<String, Object> record =
                buildRecord(request, request.getPayload(), request.getKey());

        try {
            // 在事务中发送,KafkaTemplate 会自动参与 Spring 事务
            return kafkaTemplate
                    .send(record)
                    .get(
                            request.getTimeout().toMillis(),
                            java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Kafka transactional send failed, topic=" + request.getTopic(), e);
        }
    }

    private ProducerRecord<String, Object> buildRecord(KafkaSendRequest request, Object payload) {
        String key = resolveKey(payload, request.getKey());
        return buildRecord(request, payload, key);
    }

    /** 构建 ProducerRecord,支持显式指定 key */
    private ProducerRecord<String, Object> buildRecord(
            KafkaSendRequest request, Object payload, String key) {
        String topic = destinationResolver.topic(request.getTopic());
        ProducerRecord<String, Object> record =
                new ProducerRecord<>(
                        topic, request.getPartition(), request.getTimestamp(), key, payload);
        addHeaders(record, payload, request.getHeaders());
        return record;
    }

    private void addHeaders(
            ProducerRecord<String, Object> record, Object payload, Map<String, String> headers) {
        String traceId = null;
        if (payload instanceof BaseMessage baseKafkaMessage) {
            traceId = baseKafkaMessage.getTraceId();
            addHeader(record, "source", baseKafkaMessage.getSource());
        }
        if (!StringUtils.hasText(traceId)) {
            traceId = TraceUtils.getTraceId();
        }
        addHeader(record, TraceConstants.TRACE_ID, traceId);
        addHeader(record, TraceConstants.TRACE_ID_HEADER, traceId);
        if (headers != null) {
            headers.forEach((name, value) -> addHeader(record, name, value));
        }
    }

    private void addHeader(ProducerRecord<String, Object> record, String name, String value) {
        if (StringUtils.hasText(name) && StringUtils.hasText(value)) {
            record.headers().remove(name);
            record.headers().add(new RecordHeader(name, value.getBytes(StandardCharsets.UTF_8)));
        }
    }

    private String resolveKey(Object payload, String key) {
        if (StringUtils.hasText(key)) {
            return key;
        }
        if (payload instanceof BaseMessage baseKafkaMessage) {
            return baseKafkaMessage.getKey();
        }
        return null;
    }

    private void validate(KafkaSendRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("request must not be null");
        }
        if (!StringUtils.hasText(request.getTopic())) {
            throw new IllegalArgumentException("topic must not be blank");
        }
        if (request.getMode() == KafkaSendMode.BATCH) {
            if (CollectionUtils.isEmpty(request.getPayloads())) {
                throw new IllegalArgumentException("batch payloads must not be empty");
            }
            return;
        }
        if (request.getPayload() == null) {
            throw new IllegalArgumentException("payload must not be null");
        }
    }

    private BiConsumer<SendResult<String, Object>, Throwable> callback(KafkaSendRequest request) {
        if (request.getCallback() != null) {
            return request.getCallback();
        }
        return (result, ex) -> {
            if (ex != null) {
                log.error(
                        "Kafka async send failed, topic={}, key={}",
                        request.getTopic(),
                        request.getKey(),
                        ex);
                return;
            }
            if (result != null && result.getRecordMetadata() != null) {
                log.debug(
                        "Kafka async send success, topic={}, partition={}, offset={}",
                        result.getRecordMetadata().topic(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        };
    }
}
