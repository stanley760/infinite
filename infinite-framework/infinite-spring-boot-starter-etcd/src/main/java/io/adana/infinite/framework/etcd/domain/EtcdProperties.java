package io.adana.infinite.framework.etcd.domain;

import io.adana.infinite.framework.etcd.constant.EtcdConstant;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * etcd configuration properties with validation Following internet company standards for
 * configuration management
 *
 * @author sakura
 * @date 2024-02-11
 */
@Data
@Validated
@ConfigurationProperties(prefix = EtcdConstant.INFINITE_ETCD_PREFIX_NAME)
public class EtcdProperties implements Serializable {

    @Serial private static final long serialVersionUID = 4746441330430644822L;

    /** Enable etcd client */
    private Boolean enable = false;

    /**
     * etcd server endpoints (comma-separated) Example: http://localhost:2379,http://localhost:2380
     */
    @NotBlank(message = "etcd endpoints must not be blank when enabled")
    private String endpoints;

    /** Connection timeout in milliseconds */
    @Min(value = 1000, message = "connectTimeout must be at least 1000ms")
    @Max(value = 60000, message = "connectTimeout must be at most 60000ms")
    private int connectTimeout = 5000;

    /** Enable SSL/TLS */
    private Boolean sslEnabled = false;

    /** TLS certificate configuration (only effective when sslEnabled is true) */
    private Ssl ssl = new Ssl();

    /** TLS configuration inner class */
    @Data
    public static class Ssl implements Serializable {
        @Serial private static final long serialVersionUID = 5237118834209585397L;

        /**
         * Path to the PEM-encoded CA certificate used to verify the etcd server. Required when SSL
         * is enabled unless insecureSkipVerify is explicitly set to true.
         */
        private String caPath;

        /** Path to the PEM-encoded client certificate (for mutual TLS, optional) */
        private String certPath;

        /** Path to the PEM-encoded client private key (for mutual TLS, optional) */
        private String keyPath;

        /**
         * Trust all server certificates. DEV/TEST ONLY - never enable in production. If true, a
         * loud warning is logged at startup.
         */
        private boolean insecureSkipVerify = false;
    }

    /** Username for etcd authentication (RBAC) */
    private String username;

    /** Password for etcd authentication (RBAC) */
    private String password;

    /** Enable automatic lease renewal */
    private Boolean autoRenewalEnabled = true;

    /**
     * Auto-renewal interval in seconds.
     *
     * @deprecated renewal is now delegated to jetcd's built-in keep-alive stream, which sends
     *     keep-alives automatically at ttl/3; this property is no longer used
     */
    @Deprecated
    @Min(value = 1, message = "autoRenewalInterval must be at least 1 second")
    private int autoRenewalInterval = 10;

    /** Retry configuration for transient failures */
    private Retry retry = new Retry();

    /** Metrics collection configuration */
    private Metrics metrics = new Metrics();

    /** Retry configuration inner class */
    @Data
    public static class Retry implements Serializable {
        @Serial private static final long serialVersionUID = -3982444462907781374L;

        /** Enable retry mechanism */
        private boolean enabled = true;

        /** Maximum retry attempts */
        @Min(value = 0, message = "maxAttempts must be non-negative")
        @Max(value = 10, message = "maxAttempts must be at most 10")
        private int maxAttempts = 3;

        /** Initial backoff in milliseconds */
        @Min(value = 10, message = "initialBackoffMs must be at least 10ms")
        private long initialBackoffMs = 100;

        /** Maximum backoff in milliseconds */
        @Min(value = 100, message = "maxBackoffMs must be at least 100ms")
        private long maxBackoffMs = 5000;
    }

    /** Metrics configuration inner class */
    @Data
    public static class Metrics implements Serializable {
        @Serial private static final long serialVersionUID = -1234567890123456789L;

        /** Enable metrics collection */
        private boolean enabled = true;

        /** Metrics reporting interval in seconds */
        @Min(value = 10, message = "reportIntervalSeconds must be at least 10s")
        private int reportIntervalSeconds = 60;

        /** Enable detailed latency tracking */
        private boolean enableLatencyTracking = true;

        /**
         * Whether to register metrics to a Micrometer MeterRegistry (effective only when Micrometer
         * is present on the classpath)
         */
        private boolean micrometerEnabled = true;
    }
}
