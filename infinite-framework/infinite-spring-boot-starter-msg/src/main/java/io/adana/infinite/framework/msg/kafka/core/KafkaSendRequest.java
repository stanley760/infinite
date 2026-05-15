package io.adana.infinite.framework.msg.kafka.core;

import lombok.Builder;
import lombok.Getter;
import org.springframework.kafka.support.SendResult;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

@Getter
@Builder
public class KafkaSendRequest {

    @Builder.Default
    private KafkaSendMode mode = KafkaSendMode.SYNC;

    private String topic;

    private String key;

    private Integer partition;

    private Long timestamp;

    private Object payload;

    private List<?> payloads;

    @Builder.Default
    private Map<String, String> headers = Map.of();

    @Builder.Default
    private Duration timeout = Duration.ofSeconds(3);

    private BiConsumer<SendResult<String, Object>, Throwable> callback;
}
