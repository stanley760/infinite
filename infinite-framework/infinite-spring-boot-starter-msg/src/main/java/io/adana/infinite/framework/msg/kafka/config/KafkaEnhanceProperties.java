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

    private final Retry retry = new Retry();

    private final Dlt dlt = new Dlt();

    @Data
    public static class Consumer {
        private boolean enabled = false;
        private int concurrency = 1;
        private boolean ackOnNoMatchedHandler = true;
    }

    @Data
    public static class Retry {
        private boolean enabled = false;
        private int maxAttempts = 3;
        private long initialInterval = 1000;
        private double multiplier = 2.0;
        private long maxInterval = 10000;
    }

    @Data
    public static class Dlt {
        private boolean enabled = false;
        private String suffix = ".DLT";
        private boolean samePartition = true;
        private boolean failIfSendResultIsError = true;
    }
}
