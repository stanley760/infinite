package io.adana.infinite.framework.msg.kafka.core;

public interface KafkaOperations {

    Object send(KafkaSendRequest request);
}
