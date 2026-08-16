package io.adana.infinite.framework.etcd.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

/**
 * etcd client metrics collector for monitoring and observability Following internet company
 * standards for production-grade metrics
 *
 * <p>When a Micrometer {@link MeterRegistry} is provided, metrics are additionally registered as:
 * etcd.client.requests (Counter, tag: operation), etcd.client.errors (Counter, tags:
 * operation/error), etcd.client.retries (Counter), etcd.client.latency (Timer) and
 * etcd.client.connected (Gauge). All in-memory counters keep working regardless of the registry.
 *
 * @author sakura
 * @date 2024-02-11
 */
@Slf4j
public class EtcdMetricsCollector {

    private final String clientId;

    // Operation counters
    private final AtomicLong putCount = new AtomicLong(0);
    private final AtomicLong getCount = new AtomicLong(0);
    private final AtomicLong deleteCount = new AtomicLong(0);
    private final AtomicLong txnCount = new AtomicLong(0);
    private final AtomicLong watchCount = new AtomicLong(0);
    private final AtomicLong leaseCount = new AtomicLong(0);

    // Error counters
    private final AtomicLong errorCount = new AtomicLong(0);
    private final AtomicLong retryCount = new AtomicLong(0);
    private final ConcurrentHashMap<String, AtomicLong> errorTypeCount = new ConcurrentHashMap<>();

    // Latency tracking (in milliseconds)
    private final AtomicLong totalLatency = new AtomicLong(0);
    private final AtomicLong maxLatency = new AtomicLong(0);
    private final AtomicLong minLatency = new AtomicLong(Long.MAX_VALUE);

    // Connection status
    @Getter private volatile boolean connected = false;
    private volatile long lastConnectedTime = 0;
    private volatile long lastDisconnectedTime = 0;

    // Configuration
    private final boolean enableLatencyTracking;

    // Optional Micrometer registry (null => in-memory metrics only)
    private final MeterRegistry meterRegistry;

    // Micrometer meters (lazily created; null when meterRegistry is null)
    private final ConcurrentHashMap<OperationType, Counter> requestsCounters =
            new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Counter> errorsCounters = new ConcurrentHashMap<>();
    private final Counter retriesCounter;
    private final Timer latencyTimer;

    public EtcdMetricsCollector(String clientId) {
        this(clientId, true);
    }

    public EtcdMetricsCollector(String clientId, boolean enableLatencyTracking) {
        this(clientId, enableLatencyTracking, null);
    }

    public EtcdMetricsCollector(
            String clientId, boolean enableLatencyTracking, MeterRegistry meterRegistry) {
        this.clientId = clientId;
        this.enableLatencyTracking = enableLatencyTracking;
        this.meterRegistry = meterRegistry;
        if (meterRegistry != null) {
            this.retriesCounter =
                    Counter.builder("etcd.client.retries")
                            .description("etcd client retry attempts")
                            .register(meterRegistry);
            this.latencyTimer =
                    Timer.builder("etcd.client.latency")
                            .description("etcd client operation latency")
                            .register(meterRegistry);
            Gauge.builder("etcd.client.connected", this, c -> c.isConnected() ? 1d : 0d)
                    .description("etcd client connection status (1=connected, 0=disconnected)")
                    .register(meterRegistry);
        } else {
            this.retriesCounter = null;
            this.latencyTimer = null;
        }
    }

    /** Record a successful operation */
    public void recordSuccess(OperationType opType, long latencyMs) {
        incrementCounter(opType);
        if (enableLatencyTracking) {
            updateLatency(latencyMs);
        }
        if (meterRegistry != null) {
            requestsCounters.computeIfAbsent(opType, this::buildRequestCounter).increment();
            if (enableLatencyTracking) {
                latencyTimer.record(latencyMs, TimeUnit.MILLISECONDS);
            }
        }
    }

    /** Record a failed operation */
    public void recordError(OperationType opType, String errorType) {
        errorCount.incrementAndGet();
        errorTypeCount
                .computeIfAbsent(opType + ":" + errorType, k -> new AtomicLong(0))
                .incrementAndGet();
        if (meterRegistry != null) {
            errorsCounters
                    .computeIfAbsent(opType + ":" + errorType, this::buildErrorCounter)
                    .increment();
        }
        log.warn("Operation {} failed with error type: {}", opType, errorType);
    }

    /** Record a retry attempt */
    public void recordRetry() {
        retryCount.incrementAndGet();
        if (retriesCounter != null) {
            retriesCounter.increment();
        }
    }

    /** Update connection status */
    public void updateConnectionStatus(boolean isConnected) {
        this.connected = isConnected;
        if (isConnected) {
            this.lastConnectedTime = System.currentTimeMillis();
            log.info("etcd client {} connected", clientId);
        } else {
            this.lastDisconnectedTime = System.currentTimeMillis();
            log.warn("etcd client {} disconnected", clientId);
        }
    }

    /** Get current metrics snapshot */
    public EtcdMetricsSnapshot getMetricsSnapshot() {
        long totalOps =
                putCount.get()
                        + getCount.get()
                        + deleteCount.get()
                        + txnCount.get()
                        + watchCount.get()
                        + leaseCount.get();

        double avgLatency =
                enableLatencyTracking && totalOps > 0 ? (double) totalLatency.get() / totalOps : 0;
        long maxLat = enableLatencyTracking ? maxLatency.get() : 0;
        long minLat =
                enableLatencyTracking && minLatency.get() != Long.MAX_VALUE ? minLatency.get() : 0;

        return EtcdMetricsSnapshot.builder()
                .clientId(clientId)
                .putCount(putCount.get())
                .getCount(getCount.get())
                .deleteCount(deleteCount.get())
                .txnCount(txnCount.get())
                .watchCount(watchCount.get())
                .leaseCount(leaseCount.get())
                .totalOperations(totalOps)
                .errorCount(errorCount.get())
                .retryCount(retryCount.get())
                .avgLatencyMs(avgLatency)
                .maxLatencyMs(maxLat)
                .minLatencyMs(minLat)
                .connected(connected)
                .uptimeSeconds(calculateUptimeSeconds())
                .build();
    }

    /** Reset all metrics */
    public void reset() {
        putCount.set(0);
        getCount.set(0);
        deleteCount.set(0);
        txnCount.set(0);
        watchCount.set(0);
        leaseCount.set(0);
        errorCount.set(0);
        retryCount.set(0);
        errorTypeCount.clear();
        totalLatency.set(0);
        maxLatency.set(0);
        minLatency.set(Long.MAX_VALUE);
    }

    /** Build (and register) the etcd.client.requests counter for the given operation */
    private Counter buildRequestCounter(OperationType opType) {
        return Counter.builder("etcd.client.requests")
                .tag("operation", opType.name().toLowerCase(Locale.ROOT))
                .description("etcd client requests by operation")
                .register(meterRegistry);
    }

    /** Build (and register) the etcd.client.errors counter; key format is opType:errorType */
    private Counter buildErrorCounter(String key) {
        String[] parts = key.split(":", 2);
        return Counter.builder("etcd.client.errors")
                .tag("operation", parts[0].toLowerCase(Locale.ROOT))
                .tag("error", parts.length > 1 ? parts[1] : "unknown")
                .description("etcd client errors by operation and error type")
                .register(meterRegistry);
    }

    private void incrementCounter(OperationType opType) {
        switch (opType) {
            case PUT:
                putCount.incrementAndGet();
                break;
            case GET:
                getCount.incrementAndGet();
                break;
            case DELETE:
                deleteCount.incrementAndGet();
                break;
            case TXN:
                txnCount.incrementAndGet();
                break;
            case WATCH:
                watchCount.incrementAndGet();
                break;
            case LEASE:
                leaseCount.incrementAndGet();
                break;
        }
    }

    private void updateLatency(long latencyMs) {
        totalLatency.addAndGet(latencyMs);

        long currentMax = maxLatency.get();
        while (latencyMs > currentMax) {
            if (maxLatency.compareAndSet(currentMax, latencyMs)) {
                break;
            }
            currentMax = maxLatency.get();
        }

        long currentMin = minLatency.get();
        while (latencyMs < currentMin) {
            if (minLatency.compareAndSet(currentMin, latencyMs)) {
                break;
            }
            currentMin = minLatency.get();
        }
    }

    private long calculateUptimeSeconds() {
        if (!connected) {
            return lastDisconnectedTime > 0 && lastConnectedTime > 0
                    ? (lastDisconnectedTime - lastConnectedTime) / 1000
                    : 0;
        }
        return lastConnectedTime > 0 ? (System.currentTimeMillis() - lastConnectedTime) / 1000 : 0;
    }

    /** Operation types for metrics tracking */
    public enum OperationType {
        PUT,
        GET,
        DELETE,
        TXN,
        WATCH,
        LEASE
    }

    /** Metrics snapshot for reporting */
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class EtcdMetricsSnapshot {
        private String clientId;
        private long putCount;
        private long getCount;
        private long deleteCount;
        private long txnCount;
        private long watchCount;
        private long leaseCount;
        private long totalOperations;
        private long errorCount;
        private long retryCount;
        private double avgLatencyMs;
        private long maxLatencyMs;
        private long minLatencyMs;
        private boolean connected;
        private long uptimeSeconds;

        @Override
        public String toString() {
            return String.format(
                    "EtcdMetrics[client=%s, ops=%d, errors=%d, retries=%d, avgLatency=%.2fms, connected=%s, uptime=%ds]",
                    clientId,
                    totalOperations,
                    errorCount,
                    retryCount,
                    avgLatencyMs,
                    connected,
                    uptimeSeconds);
        }
    }
}
