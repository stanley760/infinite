package io.adana.infinite.framework.msg.kafka.core;

import io.adana.infinite.framework.common.domain.consts.TraceConstants;
import io.adana.infinite.framework.common.utils.TraceUtils;
import io.adana.infinite.framework.msg.kafka.domain.BaseKafkaMessage;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;

/**
 * @author stanley
 */
@Slf4j
public class DefaultKafkaOperations implements KafkaOperations {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final KafkaDestinationResolver destinationResolver;

    public DefaultKafkaOperations(KafkaTemplate<String, Object> kafkaTemplate,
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
            case BATCH -> sendBatch(request);
        };
    }

    private SendResult<String, Object> sendSync(KafkaSendRequest request) {
        try {
            return sendRecord(request).get(request.getTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            throw new IllegalStateException("Kafka sync send failed, topic=" + request.getTopic(), e);
        }
    }

    private CompletableFuture<SendResult<String, Object>> sendAsync(KafkaSendRequest request) {
        CompletableFuture<SendResult<String, Object>> future = sendRecord(request);
        future.whenComplete(callback(request));
        return future;
    }

    private void sendOneWay(KafkaSendRequest request) {
        sendRecord(request).whenComplete((result, ex) -> {
            if (ex != null) {
                log.warn("Kafka oneway send failed, topic={}, key={}", request.getTopic(), request.getKey(), ex);
            }
        });
    }

    private List<SendResult<String, Object>> sendBatch(KafkaSendRequest request) {
        if (CollectionUtils.isEmpty(request.getPayloads())) {
            throw new IllegalArgumentException("batch payloads must not be empty");
        }
        List<SendResult<String, Object>> results = new ArrayList<>();
        for (Object payload : request.getPayloads()) {
            KafkaSendRequest itemRequest = KafkaSendRequest.builder()
                    .mode(KafkaSendMode.SYNC)
                    .topic(request.getTopic())
                    .partition(request.getPartition())
                    .timestamp(request.getTimestamp())
                    .key(resolveKey(payload, request.getKey()))
                    .payload(payload)
                    .headers(request.getHeaders())
                    .timeout(request.getTimeout())
                    .build();
            results.add(sendSync(itemRequest));
        }
        return results;
    }

    private CompletableFuture<SendResult<String, Object>> sendRecord(KafkaSendRequest request) {
        ProducerRecord<String, Object> record = buildRecord(request, request.getPayload());
        return kafkaTemplate.send(record);
    }

    private ProducerRecord<String, Object> buildRecord(KafkaSendRequest request, Object payload) {
        String topic = destinationResolver.topic(request.getTopic());
        String key = resolveKey(payload, request.getKey());
        ProducerRecord<String, Object> record = new ProducerRecord<>(
                topic,
                request.getPartition(),
                request.getTimestamp(),
                key,
                payload
        );
        addHeaders(record, payload, request.getHeaders());
        return record;
    }

    private void addHeaders(ProducerRecord<String, Object> record, Object payload, Map<String, String> headers) {
        String traceId = null;
        if (payload instanceof BaseKafkaMessage baseKafkaMessage) {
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
        if (payload instanceof BaseKafkaMessage baseKafkaMessage) {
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
                log.error("Kafka async send failed, topic={}, key={}", request.getTopic(), request.getKey(), ex);
                return;
            }
            if (result != null && result.getRecordMetadata() != null) {
                log.debug("Kafka async send success, topic={}, partition={}, offset={}",
                        result.getRecordMetadata().topic(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        };
    }
}
