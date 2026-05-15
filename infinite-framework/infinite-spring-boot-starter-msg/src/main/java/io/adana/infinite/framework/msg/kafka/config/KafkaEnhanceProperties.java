package io.adana.infinite.framework.msg.kafka.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "kafka.enhance")
public class KafkaEnhanceProperties {

    private boolean enabledIsolation = false;

    private String environment;

    private boolean annotationEnabled = true;

    private long defaultTimeout = 3000;

    private final Consumer consumer = new Consumer();

    @Data
    public static class Consumer {
        private boolean enabled = true;
        private int concurrency = 1;
        private boolean ackOnNoMatchedHandler = true;
    }
}
