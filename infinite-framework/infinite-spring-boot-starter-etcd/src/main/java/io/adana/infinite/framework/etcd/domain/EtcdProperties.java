package io.adana.infinite.framework.etcd.domain;

import io.adana.infinite.framework.etcd.constant.EtcdConstant;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author sakura
 * @description etcd configuration properties with validation
 *              Following internet company standards for configuration management
 * @date 2024-02-11
 */
@Data
@Validated
@ConfigurationProperties(prefix = EtcdConstant.INFINITE_ETCD_PREFIX_NAME)
public class EtcdProperties implements Serializable {

    @Serial
    private static final long serialVersionUID = 4746441330430644822L;

    /**
     * Enable etcd client
     */
    private Boolean enable = false;

    /**
     * etcd server endpoints (comma-separated)
     * Example: http://localhost:2379,http://localhost:2380
     */
    @NotBlank(message = "etcd endpoints must not be blank when enabled")
    private String endpoints;

    /**
     * Connection timeout in milliseconds
     */
    @Min(value = 1000, message = "connectTimeout must be at least 1000ms")
    @Max(value = 60000, message = "connectTimeout must be at most 60000ms")
    private int connectTimeout = 5000;

    /**
     * Enable SSL/TLS
     */
    private Boolean sslEnabled = false;

    /**
     * Username for etcd authentication (RBAC)
     */
    private String username;

    /**
     * Password for etcd authentication (RBAC)
     */
    private String password;

    /**
     * Enable automatic lease renewal
     */
    private Boolean autoRenewalEnabled = true;

    /**
     * Auto-renewal interval in seconds (should be less than leaseTtl / 3)
     */
    @Min(value = 1, message = "autoRenewalInterval must be at least 1 second")
    private int autoRenewalInterval = 10;

    /**
     * Retry configuration for transient failures
     */
    private Retry retry = new Retry();

    /**
     * Metrics collection configuration
     */
    private Metrics metrics = new Metrics();

    /**
     * Retry configuration inner class
     */
    @Data
    public static class Retry implements Serializable {
        @Serial
        private static final long serialVersionUID = -3982444462907781374L;

        /**
         * Enable retry mechanism
         */
        private boolean enabled = true;

        /**
         * Maximum retry attempts
         */
        @Min(value = 0, message = "maxAttempts must be non-negative")
        @Max(value = 10, message = "maxAttempts must be at most 10")
        private int maxAttempts = 3;

        /**
         * Initial backoff in milliseconds
         */
        @Min(value = 10, message = "initialBackoffMs must be at least 10ms")
        private long initialBackoffMs = 100;

        /**
         * Maximum backoff in milliseconds
         */
        @Min(value = 100, message = "maxBackoffMs must be at least 100ms")
        private long maxBackoffMs = 5000;
    }

    /**
     * Metrics configuration inner class
     */
    @Data
    public static class Metrics implements Serializable {
        @Serial
        private static final long serialVersionUID = -1234567890123456789L;

        /**
         * Enable metrics collection
         */
        private boolean enabled = true;

        /**
         * Metrics reporting interval in seconds
         */
        @Min(value = 10, message = "reportIntervalSeconds must be at least 10s")
        private int reportIntervalSeconds = 60;

        /**
         * Enable detailed latency tracking
         */
        private boolean enableLatencyTracking = true;
    }
}
