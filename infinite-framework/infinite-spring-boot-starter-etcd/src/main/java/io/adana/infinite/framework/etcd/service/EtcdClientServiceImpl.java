package io.adana.infinite.framework.etcd.service;

import com.google.common.base.Strings;
import io.adana.infinite.framework.etcd.api.EtcdClientApi;
import io.adana.infinite.framework.etcd.api.EtcdTransaction;
import io.adana.infinite.framework.etcd.api.EtcdWatchListener;
import io.adana.infinite.framework.etcd.domain.EtcdProperties;
import io.adana.infinite.framework.etcd.domain.KeyValue;
import io.adana.infinite.framework.etcd.domain.WatchEvent;
import io.adana.infinite.framework.etcd.metrics.EtcdMetricsCollector;
import io.etcd.jetcd.*;
import io.etcd.jetcd.lease.LeaseGrantResponse;
import io.etcd.jetcd.lease.LeaseKeepAliveResponse;
import io.etcd.jetcd.op.Cmp;
import io.etcd.jetcd.op.CmpTarget;
import io.etcd.jetcd.op.Op;
import io.etcd.jetcd.options.DeleteOption;
import io.etcd.jetcd.options.GetOption;
import io.etcd.jetcd.options.PutOption;
import io.etcd.jetcd.options.WatchOption;
import io.etcd.jetcd.support.CloseableClient;
import io.etcd.jetcd.watch.WatchResponse;
import io.grpc.stub.StreamObserver;
import io.micrometer.core.instrument.MeterRegistry;
import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;
import io.netty.handler.ssl.util.InsecureTrustManagerFactory;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import lombok.extern.slf4j.Slf4j;

/**
 * etcd client service implementation with async-first design Following internet company standards:
 * async, observable, resilient
 *
 * @author stanley
 * @date 2026-06-02
 */
@Slf4j
public class EtcdClientServiceImpl implements EtcdClientApi, AutoCloseable {

    private static final long KEEP_ALIVE_BACKOFF_INITIAL_MS = 1000;
    private static final long KEEP_ALIVE_BACKOFF_MAX_MS = 30000;

    private final Client client;
    private final KV kvClient;
    private final Lease leaseClient;
    private final Watch watchClient;
    private final EtcdProperties properties;
    private final EtcdMetricsCollector metricsCollector;

    // Watch management: watchId -> jetcd watcher (used by cancelWatch to avoid leaks)
    private final Map<String, Watch.Watcher> watchers = new ConcurrentHashMap<>();

    // Auto-renewal management: taskId -> jetcd keep-alive stream
    private final Map<String, CloseableClient> keepAliveTasks = new ConcurrentHashMap<>();

    // Keep-alive rebuild backoff: taskId -> current delay in ms (doubles up to the cap)
    private final Map<String, AtomicLong> keepAliveBackoffMs = new ConcurrentHashMap<>();

    // Renewal task ids that should keep running; rebuilds are skipped once a task is removed
    private final CopyOnWriteArraySet<String> activeRenewals = new CopyOnWriteArraySet<>();
    // Metrics reporting (single daemon thread, isolated from lease keep-alive which is
    // delegated to jetcd's built-in stream-based keepAlive)
    private final ScheduledExecutorService metricsScheduler =
            Executors.newScheduledThreadPool(
                    1,
                    r -> {
                        Thread t = new Thread(r, "etcd-metrics-reporter");
                        t.setDaemon(true);
                        return t;
                    });
    // set in close() to stop any pending keep-alive rebuilds
    private volatile boolean closed = false;
    // Metrics reporting
    private ScheduledFuture<?> metricsReportingTask;

    public EtcdClientServiceImpl(EtcdProperties properties) {
        this(properties, buildEtcdClient(properties), null);
    }

    public EtcdClientServiceImpl(EtcdProperties properties, MeterRegistry meterRegistry) {
        this(properties, buildEtcdClient(properties), meterRegistry);
    }

    EtcdClientServiceImpl(EtcdProperties properties, Client client) {
        this(properties, client, null);
    }

    EtcdClientServiceImpl(EtcdProperties properties, Client client, MeterRegistry meterRegistry) {
        this.properties = Objects.requireNonNull(properties, "etcd properties cannot be null");

        // Initialize metrics collector with configuration
        String clientId = "etcd-client-" + System.currentTimeMillis();
        if (properties.getMetrics() != null && properties.getMetrics().isEnabled()) {
            boolean enableLatencyTracking = properties.getMetrics().isEnableLatencyTracking();
            MeterRegistry resolvedMeterRegistry =
                    properties.getMetrics().isMicrometerEnabled() && meterRegistry != null
                            ? meterRegistry
                            : null;
            this.metricsCollector =
                    new EtcdMetricsCollector(
                            clientId, enableLatencyTracking, resolvedMeterRegistry);

            // Start periodic metrics reporting
            int reportInterval = properties.getMetrics().getReportIntervalSeconds();
            startMetricsReporting(reportInterval);
        } else {
            this.metricsCollector = null;
        }

        this.client = Objects.requireNonNull(client, "etcd client cannot be null");
        this.kvClient = client.getKVClient();
        this.leaseClient = client.getLeaseClient();
        this.watchClient = client.getWatchClient();

        log.info(
                "etcd client initialized with endpoints: {}, connect timeout: {}ms, metrics enabled: {}",
                properties.getEndpoints(),
                properties.getConnectTimeout(),
                metricsCollector != null);

        if (metricsCollector != null) {
            metricsCollector.updateConnectionStatus(true);
        }
    }

    /**
     * Build the jetcd client from configuration.
     *
     * <p>Note: jetcd 0.7.7 provides no onConnectedListener/onDisConnectedListener API on
     * ClientBuilder, so connection status remains driven by the constructor (connected=true) and
     * {@link #close()} (connected=false) instead of channel-level listeners.
     */
    private static Client buildEtcdClient(EtcdProperties properties) {
        if (properties == null || Strings.isNullOrEmpty(properties.getEndpoints())) {
            throw new IllegalArgumentException("etcd endpoints cannot be empty");
        }

        ClientBuilder clientBuilder =
                Client.builder()
                        .endpoints(properties.getEndpoints().split(","))
                        .connectTimeout(
                                java.time.Duration.ofMillis(properties.getConnectTimeout()));

        // Configure SSL/TLS if enabled
        if (Boolean.TRUE.equals(properties.getSslEnabled())) {
            clientBuilder.sslContext(buildSslContext(properties));
            log.info("SSL/TLS enabled for etcd connection");
        }

        // Configure authentication if username and password are provided
        if (!Strings.isNullOrEmpty(properties.getUsername())
                && !Strings.isNullOrEmpty(properties.getPassword())) {
            clientBuilder.user(ByteSequence.from(properties.getUsername(), StandardCharsets.UTF_8));
            clientBuilder.password(
                    ByteSequence.from(properties.getPassword(), StandardCharsets.UTF_8));
            log.info(
                    "Authentication enabled for etcd connection with user: {}",
                    properties.getUsername());
        }

        return clientBuilder.build();
    }

    /**
     * Whether the error means the lease no longer exists (not found or already expired)
     */
    private static boolean isLeaseNotFoundError(Throwable error) {
        if (error == null) {
            return false;
        }
        String message = error.getMessage();
        if (message == null) {
            return false;
        }
        String lower = message.toLowerCase(Locale.ROOT);
        return lower.contains("lease")
                && (lower.contains("not found") || lower.contains("expired"));
    }

    /**
     * Adapt a plain consumer to {@link EtcdWatchListener}, preserving legacy behavior: consumer
     * exceptions are swallowed, errors and closures are only logged at debug level.
     */
    private static EtcdWatchListener consumerListener(Consumer<WatchEvent> consumer) {
        return new EtcdWatchListener() {
            @Override
            public void onEvent(WatchEvent event) {
                try {
                    consumer.accept(event);
                } catch (Exception e) {
                    log.error("Watch listener threw exception for key: {}", event.getKey(), e);
                }
            }

            @Override
            public void onError(Throwable error) {
                log.debug("Watch error on consumer-based listener: {}", error.getMessage());
            }

            @Override
            public void onClosed() {
                log.debug("Watch closed on consumer-based listener");
            }
        };
    }

    /**
     * Build SSLContext for TLS connections.
     *
     * <p>Trust is configured from infinite.etcd.ssl.ca-path (PEM CA certificate). Trusting all
     * certificates is only allowed when infinite.etcd.ssl.insecure-skip-verify is explicitly set to
     * true, and is intended for development only.
     */
    private static SslContext buildSslContext(EtcdProperties properties) {
        EtcdProperties.Ssl ssl =
                properties.getSsl() != null ? properties.getSsl() : new EtcdProperties.Ssl();

        boolean hasCert = !Strings.isNullOrEmpty(ssl.getCertPath());
        boolean hasKey = !Strings.isNullOrEmpty(ssl.getKeyPath());
        if (hasCert != hasKey) {
            throw new IllegalStateException(
                    "Both infinite.etcd.ssl.cert-path and infinite.etcd.ssl.key-path must be set for mutual TLS");
        }

        try {
            SslContextBuilder builder = SslContextBuilder.forClient();

            if (!Strings.isNullOrEmpty(ssl.getCaPath())) {
                builder.trustManager(new File(ssl.getCaPath()));
            } else if (ssl.isInsecureSkipVerify()) {
                log.warn(
                        "infinite.etcd.ssl.insecure-skip-verify=true: the etcd client will TRUST ANY "
                                + "server certificate. Never enable this in production.");
                builder.trustManager(InsecureTrustManagerFactory.INSTANCE);
            } else {
                throw new IllegalStateException(
                        "SSL is enabled but no CA certificate is configured. Set "
                                + "infinite.etcd.ssl.ca-path to a PEM file, or explicitly set "
                                + "infinite.etcd.ssl.insecure-skip-verify=true for development "
                                + "only.");
            }

            if (hasCert) {
                builder.keyManager(new File(ssl.getCertPath()), new File(ssl.getKeyPath()));
            }

            return builder.build();
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to build SSLContext", e);
            throw new IllegalStateException("Failed to build SSLContext for etcd client", e);
        }
    }

    /**
     * Execute operation with metrics tracking
     */
    private <T> CompletableFuture<T> executeWithMetrics(
            java.util.function.Supplier<CompletableFuture<T>> futureSupplier,
            String operationName,
            EtcdMetricsCollector.OperationType opType) {
        if (properties.getRetry() != null && properties.getRetry().isEnabled()) {
            return executeWithRetry(futureSupplier, operationName, opType);
        }
        return executeWithoutRetry(futureSupplier, operationName, opType);
    }

    /**
     * Execute operation with exponential backoff retry
     */
    private <T> CompletableFuture<T> executeWithRetry(
            java.util.function.Supplier<CompletableFuture<T>> futureSupplier,
            String operationName,
            EtcdMetricsCollector.OperationType opType) {
        EtcdProperties.Retry retryConfig = properties.getRetry();
        int maxAttempts = retryConfig.getMaxAttempts();
        long initialBackoff = retryConfig.getInitialBackoffMs();
        long maxBackoff = retryConfig.getMaxBackoffMs();

        return executeWithRetryInternal(
                futureSupplier, operationName, opType, 0, maxAttempts, initialBackoff, maxBackoff);
    }

    /**
     * Internal retry implementation with exponential backoff
     */
    private <T> CompletableFuture<T> executeWithRetryInternal(
            java.util.function.Supplier<CompletableFuture<T>> futureSupplier,
            String operationName,
            EtcdMetricsCollector.OperationType opType,
            int attempt,
            int maxAttempts,
            long initialBackoff,
            long maxBackoff) {

        long startTime = System.currentTimeMillis();

        return futureSupplier
                .get()
                .thenApply(
                        result -> {
                            if (metricsCollector != null) {
                                long latency = System.currentTimeMillis() - startTime;
                                metricsCollector.recordSuccess(opType, latency);
                            }
                            return result;
                        })
                .handle(
                        (result, throwable) -> {
                            if (throwable == null) {
                                return CompletableFuture.completedFuture(result);
                            }

                            if (metricsCollector != null) {
                                metricsCollector.recordError(
                                        opType, throwable.getClass().getSimpleName());
                            }

                            // attempt is 0-based: attempt + 1 executions have run so far. Only
                            // launch another attempt while the total executions (including the
                            // first) stay within maxAttempts.
                            int executedAttempts = attempt + 1;
                            if (executedAttempts < maxAttempts && shouldRetry(throwable)) {
                                long backoffMs =
                                        calculateBackoffMs(
                                                executedAttempts, initialBackoff, maxBackoff);

                                if (metricsCollector != null) {
                                    metricsCollector.recordRetry();
                                }

                                log.warn(
                                        "Operation failed (attempt {}/{}), retrying in {}ms: {}",
                                        executedAttempts,
                                        maxAttempts,
                                        backoffMs,
                                        operationName,
                                        throwable);

                                return CompletableFuture.supplyAsync(
                                                () -> null,
                                                CompletableFuture.delayedExecutor(
                                                        backoffMs, TimeUnit.MILLISECONDS))
                                        .thenCompose(
                                                v ->
                                                        executeWithRetryInternal(
                                                                futureSupplier,
                                                                operationName,
                                                                opType,
                                                                executedAttempts,
                                                                maxAttempts,
                                                                initialBackoff,
                                                                maxBackoff));
                            }

                            log.error(
                                    "Operation failed after {} attempts: {}",
                                    executedAttempts,
                                    operationName,
                                    throwable);
                            CompletableFuture<T> failedFuture = new CompletableFuture<>();
                            failedFuture.completeExceptionally(throwable);
                            return failedFuture;
                        })
                .thenCompose(future -> future);
    }

    /**
     * Calculate exponential backoff delay
     */
    private long calculateBackoffMs(int attempt, long initialBackoff, long maxBackoff) {
        long backoff = (long) (initialBackoff * Math.pow(2, attempt - 1));
        return Math.min(backoff, maxBackoff);
    }

    // ==================== Basic KV Operations ====================

    /**
     * Determine if the exception should trigger a retry
     */
    private boolean shouldRetry(Throwable throwable) {
        if (throwable instanceof CompletionException) {
            throwable = throwable.getCause();
        }
        if (throwable == null) {
            return false;
        }

        String className = throwable.getClass().getSimpleName();
        String message = throwable.getMessage();
        if (message == null) {
            message = "";
        }

        return message.contains("UNAVAILABLE")
                || message.contains("DEADLINE_EXCEEDED")
                || message.contains("CANCELLED")
                || message.contains("ABORTED")
                || message.contains("INTERNAL")
                || message.contains("RESOURCE_EXHAUSTED")
                || className.contains("Timeout")
                || className.contains("Connection")
                || className.contains("Interrupted")
                || className.contains("ConnectException");
    }

    private <T> CompletableFuture<T> executeWithoutRetry(
            java.util.function.Supplier<CompletableFuture<T>> futureSupplier,
            String operationName,
            EtcdMetricsCollector.OperationType opType) {
        long startTime = System.currentTimeMillis();

        return futureSupplier
                .get()
                .thenApply(
                        result -> {
                            if (metricsCollector != null) {
                                long latency = System.currentTimeMillis() - startTime;
                                metricsCollector.recordSuccess(opType, latency);
                            }
                            return result;
                        })
                .exceptionally(
                        throwable -> {
                            if (metricsCollector != null) {
                                metricsCollector.recordError(
                                        opType, throwable.getClass().getSimpleName());
                            }
                            log.error("Operation failed: {}", operationName, throwable);
                            if (throwable instanceof CompletionException completionException) {
                                throw completionException;
                            }
                            throw new CompletionException(throwable);
                        });
    }

    private void validateParam(String param, String paramName) {
        if (Strings.isNullOrEmpty(param)) {
            throw new IllegalArgumentException(paramName + " cannot be null or empty");
        }
    }

    @Override
    public CompletableFuture<KeyValue> put(String key, String value) {
        validateParam(key, "key");
        validateParam(value, "value");

        ByteSequence keyBytes = ByteSequence.from(key, StandardCharsets.UTF_8);
        ByteSequence valueBytes = ByteSequence.from(value, StandardCharsets.UTF_8);

        return executeWithMetrics(
                () ->
                        kvClient.put(keyBytes, valueBytes)
                                .thenApply(
                                        putResponse -> {
                                            log.debug("Put success: key={}", key);
                                            return convertToKeyValue(
                                                    key,
                                                    value,
                                                    putResponse.getHeader().getRevision());
                                        }),
                "put: " + key,
                EtcdMetricsCollector.OperationType.PUT);
    }

    @Override
    public CompletableFuture<KeyValue> putWithLease(String key, String value, long leaseId) {
        validateParam(key, "key");
        validateParam(value, "value");

        ByteSequence keyBytes = ByteSequence.from(key, StandardCharsets.UTF_8);
        ByteSequence valueBytes = ByteSequence.from(value, StandardCharsets.UTF_8);
        PutOption putOption = PutOption.builder().withLeaseId(leaseId).build();

        return executeWithMetrics(
                () ->
                        kvClient.put(keyBytes, valueBytes, putOption)
                                .thenApply(
                                        putResponse -> {
                                            log.debug(
                                                    "Put with lease success: key={}, leaseId={}",
                                                    key,
                                                    leaseId);
                                            return convertToKeyValue(
                                                    key,
                                                    value,
                                                    putResponse.getHeader().getRevision());
                                        }),
                "putWithLease: " + key,
                EtcdMetricsCollector.OperationType.PUT);
    }

    // ==================== Prefix Operations ====================

    @Override
    public CompletableFuture<KeyValue> get(String key) {
        validateParam(key, "key");

        ByteSequence keyBytes = ByteSequence.from(key, StandardCharsets.UTF_8);

        return executeWithMetrics(
                () ->
                        kvClient.get(keyBytes)
                                .thenApply(
                                        getResponse -> {
                                            List<io.etcd.jetcd.KeyValue> kvs = getResponse.getKvs();
                                            if (kvs.isEmpty()) {
                                                log.debug("Key not found: {}", key);
                                                return null;
                                            }
                                            return convertToKeyValue(kvs.get(0));
                                        }),
                "get: " + key,
                EtcdMetricsCollector.OperationType.GET);
    }

    @Override
    public CompletableFuture<Void> delete(String key) {
        validateParam(key, "key");

        ByteSequence keyBytes = ByteSequence.from(key, StandardCharsets.UTF_8);

        return executeWithMetrics(
                () ->
                        kvClient.delete(keyBytes)
                                .thenApply(
                                        deleteResponse -> {
                                            log.debug("Delete success: key={}", key);
                                            return null;
                                        }),
                "delete: " + key,
                EtcdMetricsCollector.OperationType.DELETE);
    }

    @Override
    public CompletableFuture<Boolean> exists(String key) {
        validateParam(key, "key");
        return get(key).thenApply(Objects::nonNull);
    }

    // ==================== Sequential Node Operations ====================

    @Override
    public CompletableFuture<List<KeyValue>> getPrefix(String prefix) {
        validateParam(prefix, "prefix");

        ByteSequence prefixBytes = ByteSequence.from(prefix, StandardCharsets.UTF_8);
        GetOption getOption = GetOption.builder().isPrefix(true).build();

        return executeWithMetrics(
                () ->
                        kvClient.get(prefixBytes, getOption)
                                .thenApply(
                                        getResponse ->
                                                getResponse.getKvs().stream()
                                                        .map(this::convertToKeyValue)
                                                        .collect(Collectors.toList())),
                "getPrefix: " + prefix,
                EtcdMetricsCollector.OperationType.GET);
    }

    @Override
    public CompletableFuture<List<String>> getKeysByPrefix(String prefix) {
        validateParam(prefix, "prefix");

        ByteSequence prefixBytes = ByteSequence.from(prefix, StandardCharsets.UTF_8);
        GetOption getOption = GetOption.builder().isPrefix(true).withKeysOnly(true).build();

        return executeWithMetrics(
                () ->
                        kvClient.get(prefixBytes, getOption)
                                .thenApply(
                                        getResponse ->
                                                getResponse.getKvs().stream()
                                                        .map(
                                                                kv ->
                                                                        kv.getKey()
                                                                                .toString(
                                                                                        StandardCharsets
                                                                                                .UTF_8))
                                                        .collect(Collectors.toList())),
                "getKeysByPrefix: " + prefix,
                EtcdMetricsCollector.OperationType.GET);
    }

    @Override
    public CompletableFuture<Long> deletePrefix(String prefix) {
        validateParam(prefix, "prefix");

        ByteSequence prefixBytes = ByteSequence.from(prefix, StandardCharsets.UTF_8);

        return executeWithMetrics(
                () ->
                        kvClient.delete(prefixBytes, DeleteOption.builder().isPrefix(true).build())
                                .thenApply(
                                        deleteResponse -> {
                                            long deletedCount = deleteResponse.getDeleted();
                                            log.debug(
                                                    "Delete prefix success: prefix={}, deleted={}",
                                                    prefix,
                                                    deletedCount);
                                            return deletedCount;
                                        }),
                "deletePrefix: " + prefix,
                EtcdMetricsCollector.OperationType.DELETE);
    }

    // ==================== Lease Management ====================

    @Override
    public CompletableFuture<String> createSequentialNode(String basePath, String data) {
        validateParam(basePath, "basePath");
        validateParam(data, "data");

        String sequence =
                System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8);
        String actualPath =
                basePath.endsWith("/") ? basePath + sequence : basePath + "-" + sequence;

        return put(actualPath, data)
                .thenApply(
                        kv -> {
                            log.info("Created sequential node: {}", actualPath);
                            return actualPath;
                        });
    }

    @Override
    public CompletableFuture<String> createEphemeralSequentialNode(
            String basePath, String data, long ttlSeconds) {
        validateParam(basePath, "basePath");
        validateParam(data, "data");

        if (ttlSeconds <= 0) {
            throw new IllegalArgumentException("TTL must be positive for ephemeral nodes");
        }

        return grantLease(ttlSeconds)
                .thenCompose(
                        leaseId -> {
                            long leaseIdPrim = leaseId; // Unbox Long to long
                            String sequence =
                                    System.currentTimeMillis()
                                            + "-"
                                            + UUID.randomUUID().toString().substring(0, 8);
                            String actualPath =
                                    basePath.endsWith("/")
                                            ? basePath + sequence
                                            : basePath + "-" + sequence;

                            if (Boolean.TRUE.equals(properties.getAutoRenewalEnabled())) {
                                return startAutoRenewal(leaseIdPrim)
                                        .thenCompose(
                                                taskId ->
                                                        putWithLease(actualPath, data, leaseIdPrim)
                                                                .thenApply(kv -> actualPath)
                                                                .exceptionally(
                                                                        ex -> {
                                                                            cleanupFailedEphemeralNode(
                                                                                    taskId,
                                                                                    leaseIdPrim);
                                                                            throw new CompletionException(
                                                                                    ex);
                                                                        }));
                            } else {
                                return putWithLease(actualPath, data, leaseIdPrim)
                                        .thenApply(kv -> actualPath);
                            }
                        });
    }

    /**
     * Clean up after a failed ephemeral node creation: stop the keep-alive stream and revoke the
     * lease so it does not linger until TTL expiry.
     */
    private void cleanupFailedEphemeralNode(String taskId, long leaseId) {
        stopAutoRenewal(taskId);
        revokeLease(leaseId)
                .whenComplete(
                        (v, t) -> {
                            if (t != null) {
                                log.warn(
                                        "Failed to revoke lease {} after node creation failure",
                                        leaseId,
                                        t);
                            }
                        });
    }

    @Override
    public CompletableFuture<Long> grantLease(long ttlSeconds) {
        if (ttlSeconds <= 0) {
            throw new IllegalArgumentException("TTL must be positive");
        }

        return executeWithMetrics(
                () ->
                        leaseClient
                                .grant(ttlSeconds)
                                .thenApply(LeaseGrantResponse::getID)
                                .thenApply(
                                        leaseId -> {
                                            log.info(
                                                    "Granted lease: {} with TTL: {}s",
                                                    leaseId,
                                                    ttlSeconds);
                                            return leaseId;
                                        }),
                "grantLease: " + ttlSeconds + "s",
                EtcdMetricsCollector.OperationType.LEASE);
    }

    @Override
    public CompletableFuture<Void> revokeLease(long leaseId) {
        return executeWithMetrics(
                () ->
                        leaseClient
                                .revoke(leaseId)
                                .thenRun(
                                        () -> {
                                            log.info("Revoked lease: {}", leaseId);
                                        }),
                "revokeLease: " + leaseId,
                EtcdMetricsCollector.OperationType.LEASE);
    }

    @Override
    public CompletableFuture<Void> keepAliveOnce(long leaseId) {
        return executeWithMetrics(
                () ->
                        leaseClient
                                .keepAliveOnce(leaseId)
                                .thenRun(() -> log.debug("Keep-alive once for lease: {}", leaseId)),
                "keepAliveOnce: " + leaseId,
                EtcdMetricsCollector.OperationType.LEASE);
    }

    /**
     * Start auto-renewal for a lease using jetcd's built-in stream-based keep-alive. The client
     * sends keep-alive requests automatically (roughly every ttl/3), so no extra scheduler threads
     * are occupied. If the stream dies with an error it is rebuilt automatically with exponential
     * backoff.
     */
    @Override
    public CompletableFuture<String> startAutoRenewal(long leaseId) {
        String taskId = UUID.randomUUID().toString();
        return openKeepAliveStream(taskId, leaseId)
                .thenApply(
                        id -> {
                            activeRenewals.add(id);
                            log.info(
                                    "Started auto-renewal (jetcd keep-alive stream) for lease: {}"
                                            + " with task ID: {}",
                                    leaseId,
                                    id);
                            return id;
                        });
    }

    /**
     * Open (or reopen) the jetcd keep-alive stream for a lease and register it under the given task
     * ID. Used both by {@link #startAutoRenewal(long)} and by the automatic rebuild after a stream
     * error.
     */
    private CompletableFuture<String> openKeepAliveStream(String taskId, long leaseId) {
        try {
            CloseableClient keepAlive =
                    leaseClient.keepAlive(
                            leaseId,
                            new StreamObserver<LeaseKeepAliveResponse>() {
                                @Override
                                public void onNext(LeaseKeepAliveResponse response) {
                                    log.debug(
                                            "Lease {} renewed, TTL: {}s",
                                            leaseId,
                                            response.getTTL());
                                    // a successful keep-alive response proves the stream works:
                                    // reset the rebuild backoff
                                    AtomicLong backoff = keepAliveBackoffMs.get(taskId);
                                    if (backoff != null) {
                                        backoff.set(KEEP_ALIVE_BACKOFF_INITIAL_MS);
                                    }
                                }

                                @Override
                                public void onError(Throwable throwable) {
                                    handleKeepAliveTerminated(taskId, leaseId, throwable, false);
                                }

                                @Override
                                public void onCompleted() {
                                    handleKeepAliveTerminated(taskId, leaseId, null, true);
                                }
                            });
            keepAliveTasks.put(taskId, keepAlive);
            return CompletableFuture.completedFuture(taskId);
        } catch (Exception e) {
            log.error("Failed to open keep-alive stream for lease: {}", leaseId, e);
            return CompletableFuture.failedFuture(e);
        }
    }

    // ==================== Watch Mechanism ====================

    /**
     * Handle termination of a keep-alive stream: remove the stream mapping and, unless the stream
     * completed normally, the lease no longer exists, the service is closed, or the task was
     * stopped, rebuild the stream after an exponential backoff.
     */
    private void handleKeepAliveTerminated(
            String taskId, long leaseId, Throwable error, boolean completedNormally) {
        keepAliveTasks.remove(taskId);
        if (completedNormally) {
            log.info("Keep-alive stream completed for lease: {}", leaseId);
            return;
        }
        log.error("Keep-alive stream error for lease: {}", leaseId, error);
        if (isLeaseNotFoundError(error)) {
            log.info(
                    "Lease {} no longer exists, giving up keep-alive for task: {}",
                    leaseId,
                    taskId);
            return;
        }
        if (closed || !activeRenewals.contains(taskId)) {
            log.info(
                    "Not rebuilding keep-alive stream for task: {} (service closed or task"
                            + " stopped)",
                    taskId);
            return;
        }
        long backoffMs =
                keepAliveBackoffMs
                        .computeIfAbsent(taskId, k -> new AtomicLong(KEEP_ALIVE_BACKOFF_INITIAL_MS))
                        .getAndUpdate(current -> Math.min(current * 2, KEEP_ALIVE_BACKOFF_MAX_MS));
        log.info(
                "Rebuilding keep-alive stream for lease: {} (task: {}) in {}ms",
                leaseId,
                taskId,
                backoffMs);
        CompletableFuture.supplyAsync(
                        () -> null,
                        CompletableFuture.delayedExecutor(backoffMs, TimeUnit.MILLISECONDS))
                .thenCompose(
                        v -> {
                            // the task may have been stopped while waiting out the backoff
                            if (closed || !activeRenewals.contains(taskId)) {
                                return CompletableFuture.completedFuture(taskId);
                            }
                            return openKeepAliveStream(taskId, leaseId);
                        })
                .whenComplete(
                        (v, t) -> {
                            if (t != null) {
                                log.warn(
                                        "Keep-alive stream rebuild failed for lease: {}",
                                        leaseId,
                                        t);
                            }
                        });
    }

    @Override
    public CompletableFuture<Void> stopAutoRenewal(String renewalTaskId) {
        // deregister first so no rebuild can be scheduled once the stream is closed
        activeRenewals.remove(renewalTaskId);
        keepAliveBackoffMs.remove(renewalTaskId);
        CloseableClient keepAlive = keepAliveTasks.remove(renewalTaskId);
        if (keepAlive != null) {
            try {
                keepAlive.close();
            } catch (Exception e) {
                log.warn("Failed to close keep-alive stream: {}", renewalTaskId, e);
            }
            log.info("Stopped auto-renewal task: {}", renewalTaskId);
        }
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<String> watchKey(String key, Consumer<WatchEvent> listener) {
        return watchKey(key, consumerListener(listener));
    }

    @Override
    public CompletableFuture<String> watchPrefix(String prefix, Consumer<WatchEvent> listener) {
        return watchPrefix(prefix, consumerListener(listener));
    }

    @Override
    public CompletableFuture<String> watchKey(String key, EtcdWatchListener listener) {
        return doWatch(key, WatchOption.DEFAULT, listener);
    }

    @Override
    public CompletableFuture<String> watchPrefix(String prefix, EtcdWatchListener listener) {
        return doWatch(prefix, WatchOption.builder().isPrefix(true).build(), listener);
    }

    private CompletableFuture<String> doWatch(
            String key, WatchOption option, EtcdWatchListener listener) {
        validateParam(key, "key");
        Objects.requireNonNull(listener, "watch listener cannot be null");

        String watchId = UUID.randomUUID().toString();
        ByteSequence keyBytes = ByteSequence.from(key, StandardCharsets.UTF_8);
        WatchOption prevKvOption =
                WatchOption.newBuilder().isPrefix(option.isPrefix()).withPrevKV(true).build();

        CompletableFuture<String> watchFuture = new CompletableFuture<>();
        try {
            Watch.Watcher watcher =
                    watchClient.watch(
                            keyBytes,
                            prevKvOption,
                            new Watch.Listener() {
                                @Override
                                public void onNext(WatchResponse response) {
                                    response.getEvents()
                                            .forEach(
                                                    event ->
                                                            safeAccept(
                                                                    listener,
                                                                    convertToWatchEvent(event)));
                                }

                                @Override
                                public void onError(Throwable error) {
                                    log.error("Watch failed for key: {}", key, error);
                                    watchers.remove(watchId);
                                    // if the error arrives before the watch registration
                                    // completes, fail the future instead of completing it below
                                    watchFuture.completeExceptionally(error);
                                    safeNotifyError(listener, key, error);
                                }

                                @Override
                                public void onCompleted() {
                                    log.debug("Watch closed for key: {}", key);
                                    watchers.remove(watchId);
                                    safeNotifyClosed(listener, key);
                                }
                            });
            watchers.put(watchId, watcher);
            log.info("Created watch for key: {} with ID: {}", key, watchId);
            // jetcd 0.7.7 has no onWatchRegistered callback: the watcher handle is returned
            // synchronously once the create request is accepted, so the future completes here;
            // errors raised before this point complete the future exceptionally instead.
            watchFuture.complete(watchId);
            return watchFuture;
        } catch (Exception e) {
            log.error("Failed to create watch for key: {}", key, e);
            watchFuture.completeExceptionally(e);
            return watchFuture;
        }
    }

    /**
     * Invoke the user listener, guarding against user code throwing and killing the watch
     */
    private void safeAccept(EtcdWatchListener listener, WatchEvent event) {
        try {
            listener.onEvent(event);
        } catch (Exception e) {
            log.error("Watch listener threw exception for key: {}", event.getKey(), e);
        }
    }

    /**
     * Notify the user listener of a watch error, guarding against user code throwing
     */
    private void safeNotifyError(EtcdWatchListener listener, String key, Throwable error) {
        try {
            listener.onError(error);
        } catch (Exception e) {
            log.error("Watch listener onError threw exception for key: {}", key, e);
        }
    }

    /**
     * Notify the user listener of watch closure, guarding against user code throwing
     */
    private void safeNotifyClosed(EtcdWatchListener listener, String key) {
        try {
            listener.onClosed();
        } catch (Exception e) {
            log.error("Watch listener onClosed threw exception for key: {}", key, e);
        }
    }

    // ==================== Transaction Support ====================

    @Override
    public CompletableFuture<Void> cancelWatch(String watchId) {
        Watch.Watcher watcher = watchers.remove(watchId);
        if (watcher == null) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("Unknown watch id: " + watchId));
        }
        try {
            watcher.close();
            log.info("Cancelled watch: {}", watchId);
            return CompletableFuture.completedFuture(null);
        } catch (Exception e) {
            log.warn("Failed to cancel watch: {}", watchId, e);
            return CompletableFuture.failedFuture(e);
        }
    }

    @Override
    public CompletableFuture<Boolean> executeTransaction(EtcdTransaction txn) {
        if (txn == null || txn.getConditions() == null || txn.getConditions().isEmpty()) {
            throw new IllegalArgumentException("Transaction must have at least one condition");
        }

        return executeWithMetrics(
                () -> {
                    try {
                        // Build transaction using jetcd 0.8+ Txn API
                        Txn txnOp = kvClient.txn();

                        // Build conditions (If clause)
                        Cmp[] cmps =
                                txn.getConditions().stream()
                                        .map(this::buildCompare)
                                        .toArray(Cmp[]::new);

                        // Build success operations (Then clause)
                        Op[] successOps =
                                txn.getSuccessOps() != null && !txn.getSuccessOps().isEmpty()
                                        ? txn.getSuccessOps().stream()
                                        .map(this::buildTxnOp)
                                        .toArray(Op[]::new)
                                        : new Op[0];

                        // Build failure operations (Else clause)
                        Op[] failureOps =
                                txn.getFailureOps() != null && !txn.getFailureOps().isEmpty()
                                        ? txn.getFailureOps().stream()
                                        .map(this::buildTxnOp)
                                        .toArray(Op[]::new)
                                        : new Op[0];

                        // Execute transaction atomically
                        log.debug(
                                "Executing transaction with {} conditions, {} success ops, {} failure ops",
                                cmps.length,
                                successOps.length,
                                failureOps.length);

                        return txnOp.If(cmps)
                                .Then(successOps)
                                .Else(failureOps)
                                .commit()
                                .thenApply(
                                        response -> {
                                            boolean succeeded = response.isSucceeded();
                                            log.info(
                                                    "Transaction {} - revision: {}",
                                                    succeeded ? "succeeded" : "failed",
                                                    response.getHeader().getRevision());
                                            return succeeded;
                                        });
                    } catch (Exception e) {
                        log.error("Failed to build transaction", e);
                        return CompletableFuture.failedFuture(e);
                    }
                },
                "executeTransaction",
                EtcdMetricsCollector.OperationType.TXN);
    }

    /**
     * Build etcd comparison operation from domain condition
     */
    private Cmp buildCompare(EtcdTransaction.TxnCondition cond) {
        ByteSequence keyBytes = ByteSequence.from(cond.getKey(), StandardCharsets.UTF_8);
        Cmp.Op op = convertToCompareOp(cond.getResult());

        switch (cond.getTarget()) {
            case VALUE:
                if (cond.getCompareValue() == null) {
                    throw new IllegalArgumentException(
                            "compareValue is required for VALUE comparison");
                }
                ByteSequence valueBytes =
                        ByteSequence.from(cond.getCompareValue(), StandardCharsets.UTF_8);
                return new Cmp(keyBytes, op, CmpTarget.value(valueBytes));

            case VERSION:
                return new Cmp(keyBytes, op, CmpTarget.version(requireCompareRevision(cond)));

            case MOD_REVISION:
                return new Cmp(keyBytes, op, CmpTarget.modRevision(requireCompareRevision(cond)));

            case CREATE_REVISION:
                return new Cmp(
                        keyBytes, op, CmpTarget.createRevision(requireCompareRevision(cond)));

            default:
                throw new IllegalArgumentException(
                        "Unsupported compare target: " + cond.getTarget());
        }
    }

    /**
     * Resolve the required revision value for version/revision comparisons
     */
    private long requireCompareRevision(EtcdTransaction.TxnCondition cond) {
        if (cond.getCompareRevision() == null) {
            throw new IllegalArgumentException(
                    "compareRevision is required for " + cond.getTarget() + " comparison");
        }
        return cond.getCompareRevision();
    }

    /**
     * Convert domain comparison result to jetcd Compare.Op
     */
    private Cmp.Op convertToCompareOp(EtcdTransaction.TxnCondition.CompareResult result) {
        return switch (result) {
            case EQUAL -> Cmp.Op.EQUAL;
            case NOT_EQUAL -> Cmp.Op.NOT_EQUAL;
            case LESS -> Cmp.Op.LESS;
            case GREATER -> Cmp.Op.GREATER;
        };
    }

    // ==================== Helper Methods ====================

    /**
     * Build etcd operation from domain operation
     */
    private Op buildTxnOp(EtcdTransaction.TxnOperation op) {
        ByteSequence keyBytes = ByteSequence.from(op.getKey(), StandardCharsets.UTF_8);

        switch (op.getOpType()) {
            case PUT:
                if (op.getValue() == null) {
                    throw new IllegalArgumentException("Value is required for PUT operation");
                }
                ByteSequence valueBytes = ByteSequence.from(op.getValue(), StandardCharsets.UTF_8);
                PutOption.Builder putBuilder = PutOption.builder();
                if (op.getLeaseId() != null && op.getLeaseId() > 0) {
                    putBuilder.withLeaseId(op.getLeaseId());
                }
                return Op.TxnOp.put(keyBytes, valueBytes, putBuilder.build());

            case DELETE:
                return Op.TxnOp.delete(keyBytes, DeleteOption.DEFAULT);

            default:
                throw new IllegalArgumentException("Unsupported operation type: " + op.getOpType());
        }
    }

    private KeyValue convertToKeyValue(String key, String value, long revision) {
        return KeyValue.builder()
                .key(key)
                .value(value)
                .revision(revision)
                .modRevision(revision)
                .version(1L)
                .build();
    }

    private KeyValue convertToKeyValue(io.etcd.jetcd.KeyValue kv) {
        if (kv == null) {
            return null;
        }
        return KeyValue.builder()
                .key(kv.getKey().toString(StandardCharsets.UTF_8))
                .value(kv.getValue().toString(StandardCharsets.UTF_8))
                .revision(kv.getModRevision())
                .createRevision(kv.getCreateRevision())
                .modRevision(kv.getModRevision())
                .version(kv.getVersion())
                .lease(kv.getLease())
                .build();
    }

    private WatchEvent convertToWatchEvent(io.etcd.jetcd.watch.WatchEvent event) {
        io.etcd.jetcd.watch.WatchEvent.EventType eventType = event.getEventType();
        WatchEvent.EventType type =
                eventType == io.etcd.jetcd.watch.WatchEvent.EventType.PUT
                        ? WatchEvent.EventType.PUT
                        : WatchEvent.EventType.DELETE;

        io.etcd.jetcd.KeyValue kv = event.getKeyValue();
        io.etcd.jetcd.KeyValue prevKv = event.getPrevKV();

        return WatchEvent.builder()
                .eventType(type)
                .key(kv.getKey().toString(StandardCharsets.UTF_8))
                .value(
                        type == WatchEvent.EventType.DELETE
                                ? null
                                : kv.getValue().toString(StandardCharsets.UTF_8))
                .prevValue(
                        prevKv == null ? null : prevKv.getValue().toString(StandardCharsets.UTF_8))
                .revision(kv.getModRevision())
                .build();
    }

    /**
     * Start periodic metrics reporting
     */
    private void startMetricsReporting(int intervalSeconds) {
        if (metricsCollector == null || intervalSeconds <= 0) {
            return;
        }

        metricsReportingTask =
                metricsScheduler.scheduleAtFixedRate(
                        () -> {
                            try {
                                EtcdMetricsCollector.EtcdMetricsSnapshot snapshot =
                                        metricsCollector.getMetricsSnapshot();
                                log.info("etcd metrics: {}", snapshot);
                            } catch (Exception e) {
                                log.error("Failed to report metrics", e);
                            }
                        },
                        intervalSeconds,
                        intervalSeconds,
                        TimeUnit.SECONDS);

        log.info("Started metrics reporting with interval: {}s", intervalSeconds);
    }

    @Override
    public void close() {
        closed = true;

        // Stop metrics reporting
        if (metricsReportingTask != null) {
            metricsReportingTask.cancel(false);
        }
        metricsScheduler.shutdown();
        try {
            if (!metricsScheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                log.warn("etcd metrics scheduler did not terminate in time");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Close all keep-alive streams
        keepAliveTasks
                .values()
                .forEach(
                        keepAlive -> {
                            try {
                                keepAlive.close();
                            } catch (Exception e) {
                                log.warn("Failed to close keep-alive stream during shutdown", e);
                            }
                        });
        keepAliveTasks.clear();
        activeRenewals.clear();
        keepAliveBackoffMs.clear();

        // Close all watchers
        watchers.values()
                .forEach(
                        watcher -> {
                            try {
                                watcher.close();
                            } catch (Exception e) {
                                log.warn("Failed to close watcher during shutdown", e);
                            }
                        });
        watchers.clear();

        // Close etcd clients
        if (watchClient != null) {
            watchClient.close();
        }
        if (leaseClient != null) {
            leaseClient.close();
        }
        if (kvClient != null) {
            kvClient.close();
        }
        if (client != null) {
            client.close();
        }

        if (metricsCollector != null) {
            metricsCollector.updateConnectionStatus(false);
        }

        log.info("etcd client closed");
    }
}
