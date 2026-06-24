package io.adana.infinite.framework.etcd.service;

import com.google.common.base.Strings;
import io.adana.infinite.framework.etcd.api.EtcdClientApi;
import io.adana.infinite.framework.etcd.api.EtcdTransaction;
import io.adana.infinite.framework.etcd.domain.EtcdProperties;
import io.adana.infinite.framework.etcd.domain.KeyValue;
import io.adana.infinite.framework.etcd.domain.WatchEvent;
import io.adana.infinite.framework.etcd.metrics.EtcdMetricsCollector;
import io.etcd.jetcd.*;
import io.etcd.jetcd.lease.LeaseGrantResponse;
import io.etcd.jetcd.op.Cmp;
import io.etcd.jetcd.op.CmpTarget;
import io.etcd.jetcd.op.Op;
import io.etcd.jetcd.options.DeleteOption;
import io.etcd.jetcd.options.GetOption;
import io.etcd.jetcd.options.PutOption;
import io.etcd.jetcd.options.WatchOption;
import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;
import io.netty.handler.ssl.util.InsecureTrustManagerFactory;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

/**
 * @author stanley
 * @description etcd client service implementation with async-first design Following internet
 *     company standards: async, observable, resilient
 * @date 2026-06-02
 */
@Slf4j
public class EtcdClientServiceImpl implements EtcdClientApi, AutoCloseable {

    private final Client client;
    private final KV kvClient;
    private final Lease leaseClient;
    private final Watch watchClient;
    private final EtcdProperties properties;
    private final EtcdMetricsCollector metricsCollector;

    // Auto-renewal management
    private final Map<String, ScheduledFuture<?>> renewalTasks = new ConcurrentHashMap<>();
    private final ScheduledExecutorService renewalScheduler =
            Executors.newScheduledThreadPool(
                    2,
                    r -> {
                        Thread t = new Thread(r, "etcd-lease-renewal");
                        t.setDaemon(true);
                        return t;
                    });

    // Metrics reporting
    private ScheduledFuture<?> metricsReportingTask;

    private final AtomicLong activeLeases = new AtomicLong(0);

    public EtcdClientServiceImpl(EtcdProperties properties) {
        this.properties = properties;

        // Initialize metrics collector with configuration
        String clientId = "etcd-client-" + System.currentTimeMillis();
        if (properties.getMetrics() != null && properties.getMetrics().isEnabled()) {
            boolean enableLatencyTracking = properties.getMetrics().isEnableLatencyTracking();
            this.metricsCollector = new EtcdMetricsCollector(clientId, enableLatencyTracking);

            // Start periodic metrics reporting
            int reportInterval = properties.getMetrics().getReportIntervalSeconds();
            startMetricsReporting(reportInterval);
        } else {
            this.metricsCollector = null;
        }

        if (Strings.isNullOrEmpty(properties.getEndpoints())) {
            throw new IllegalArgumentException("etcd endpoints cannot be empty");
        }

        // Build etcd client with configuration
        ClientBuilder clientBuilder =
                Client.builder()
                        .endpoints(properties.getEndpoints().split(","))
                        .connectTimeout(
                                java.time.Duration.ofMillis(properties.getConnectTimeout()));

        // Configure SSL/TLS if enabled
        if (Boolean.TRUE.equals(properties.getSslEnabled())) {
            clientBuilder.sslContext(buildSslContext());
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

        this.client = clientBuilder.build();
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

    /** Execute operation with metrics tracking */
    private <T> CompletableFuture<T> executeWithMetrics(
            java.util.function.Supplier<CompletableFuture<T>> futureSupplier,
            String operationName,
            EtcdMetricsCollector.OperationType opType) {
        if (properties.getRetry() != null && properties.getRetry().isEnabled()) {
            return executeWithRetry(futureSupplier, operationName, opType);
        }
        return executeWithoutRetry(futureSupplier, operationName, opType);
    }

    /** Execute operation with exponential backoff retry */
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

    /** Internal retry implementation with exponential backoff */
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

                            if (attempt < maxAttempts && shouldRetry(throwable)) {
                                int nextAttempt = attempt + 1;
                                long backoffMs =
                                        calculateBackoffMs(nextAttempt, initialBackoff, maxBackoff);

                                if (metricsCollector != null) {
                                    metricsCollector.recordRetry();
                                }

                                log.warn(
                                        "Operation failed (attempt {}/{}), retrying in {}ms: {}",
                                        attempt,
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
                                                                nextAttempt,
                                                                maxAttempts,
                                                                initialBackoff,
                                                                maxBackoff));
                            }

                            log.error(
                                    "Operation failed after {} attempts: {}",
                                    attempt,
                                    operationName,
                                    throwable);
                            CompletableFuture<T> failedFuture = new CompletableFuture<>();
                            failedFuture.completeExceptionally(throwable);
                            return failedFuture;
                        })
                .thenCompose(future -> future);
    }

    /** Calculate exponential backoff delay */
    private long calculateBackoffMs(int attempt, long initialBackoff, long maxBackoff) {
        long backoff = (long) (initialBackoff * Math.pow(2, attempt - 1));
        return Math.min(backoff, maxBackoff);
    }

    /** Determine if the exception should trigger a retry */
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
                            throw new CompletionException(throwable);
                        });
    }

    private void validateParam(String param, String paramName) {
        if (Strings.isNullOrEmpty(param)) {
            throw new IllegalArgumentException(paramName + " cannot be null or empty");
        }
    }

    // ==================== Basic KV Operations ====================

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

    // ==================== Prefix Operations ====================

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

    // ==================== Sequential Node Operations ====================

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
                                                                            stopAutoRenewal(taskId)
                                                                                    .join();
                                                                            throw new CompletionException(
                                                                                    ex);
                                                                        }));
                            } else {
                                return putWithLease(actualPath, data, leaseIdPrim)
                                        .thenApply(kv -> actualPath);
                            }
                        });
    }

    // ==================== Lease Management ====================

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
                                            activeLeases.incrementAndGet();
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
                                            activeLeases.decrementAndGet();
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

    @Override
    public CompletableFuture<String> startAutoRenewal(long leaseId) {
        String taskId = UUID.randomUUID().toString();
        int interval = properties.getAutoRenewalInterval();

        ScheduledFuture<?> future =
                renewalScheduler.scheduleAtFixedRate(
                        () -> {
                            try {
                                keepAliveOnce(leaseId).join();
                            } catch (Exception e) {
                                log.error("Auto-renewal failed for lease: {}", leaseId, e);
                            }
                        },
                        interval,
                        interval,
                        TimeUnit.SECONDS);

        renewalTasks.put(taskId, future);
        log.info("Started auto-renewal for lease: {} with task ID: {}", leaseId, taskId);

        return CompletableFuture.completedFuture(taskId);
    }

    @Override
    public CompletableFuture<Void> stopAutoRenewal(String renewalTaskId) {
        ScheduledFuture<?> future = renewalTasks.remove(renewalTaskId);
        if (future != null) {
            future.cancel(false);
            log.info("Stopped auto-renewal task: {}", renewalTaskId);
        }
        return CompletableFuture.completedFuture(null);
    }

    // ==================== Watch Mechanism ====================

    @Override
    public CompletableFuture<String> watchKey(String key, Consumer<WatchEvent> listener) {
        validateParam(key, "key");

        String watchId = UUID.randomUUID().toString();
        ByteSequence keyBytes = ByteSequence.from(key, StandardCharsets.UTF_8);

        watchClient.watch(
                keyBytes,
                watchResponse ->
                        watchResponse
                                .getEvents()
                                .forEach(
                                        event -> {
                                            WatchEvent watchEvent = convertToWatchEvent(event);
                                            listener.accept(watchEvent);
                                        }));

        log.info("Created watch for key: {} with ID: {}", key, watchId);
        return CompletableFuture.completedFuture(watchId);
    }

    @Override
    public CompletableFuture<String> watchPrefix(String prefix, Consumer<WatchEvent> listener) {
        validateParam(prefix, "prefix");

        String watchId = UUID.randomUUID().toString();
        ByteSequence prefixBytes = ByteSequence.from(prefix, StandardCharsets.UTF_8);
        WatchOption watchOption = WatchOption.builder().isPrefix(true).build();

        watchClient.watch(
                prefixBytes,
                watchOption,
                watchResponse ->
                        watchResponse
                                .getEvents()
                                .forEach(
                                        event -> {
                                            WatchEvent watchEvent = convertToWatchEvent(event);
                                            listener.accept(watchEvent);
                                        }));

        log.info("Created watch for prefix: {} with ID: {}", prefix, watchId);
        return CompletableFuture.completedFuture(watchId);
    }

    @Override
    public CompletableFuture<Void> cancelWatch(String watchId) {
        // Jetcd doesn't provide direct cancel by ID, would need to track watchers
        log.info("Cancel watch requested for ID: {} (not fully implemented)", watchId);
        return CompletableFuture.completedFuture(null);
    }

    // ==================== Transaction Support ====================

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

    /** Build etcd comparison operation from domain condition */
    private Cmp buildCompare(EtcdTransaction.TxnCondition cond) {
        ByteSequence keyBytes = ByteSequence.from(cond.getKey(), StandardCharsets.UTF_8);

        // Build comparison based on target type and result
        switch (cond.getTarget()) {
            case VALUE:
                if (cond.getCompareValue() == null) {
                    throw new IllegalArgumentException(
                            "compareValue is required for VALUE comparison");
                }
                ByteSequence valueBytes =
                        ByteSequence.from(cond.getCompareValue(), StandardCharsets.UTF_8);
                return convertToCompare(keyBytes, cond.getResult(), valueBytes);

            case VERSION:
            case MOD_REVISION:
            case CREATE_REVISION:
                if (cond.getCompareRevision() == null) {
                    throw new IllegalArgumentException(
                            "compareRevision is required for revision comparison");
                }
                return convertToCompare(keyBytes, cond.getResult(), cond.getCompareRevision());

            default:
                throw new IllegalArgumentException(
                        "Unsupported compare target: " + cond.getTarget());
        }
    }

    /** Convert domain comparison result to jetcd Compare.Op */
    private Cmp.Op convertToCompareOp(EtcdTransaction.TxnCondition.CompareResult result) {
        return switch (result) {
            case EQUAL -> Cmp.Op.EQUAL;
            case NOT_EQUAL -> Cmp.Op.NOT_EQUAL;
            case LESS -> Cmp.Op.LESS;
            case GREATER -> Cmp.Op.GREATER;
        };
    }

    /** Build value-based comparison */
    private Cmp convertToCompare(
            ByteSequence key,
            EtcdTransaction.TxnCondition.CompareResult result,
            ByteSequence value) {
        Cmp.Op op = convertToCompareOp(result);
        return new Cmp(key, op, CmpTarget.value(value));
    }

    /** Build revision-based comparison */
    private Cmp convertToCompare(
            ByteSequence key, EtcdTransaction.TxnCondition.CompareResult result, long revision) {
        Cmp.Op op = convertToCompareOp(result);
        return new Cmp(key, op, CmpTarget.version(revision));
    }

    /** Build etcd operation from domain operation */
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

    // ==================== Helper Methods ====================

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

        return WatchEvent.builder()
                .eventType(type)
                .key(event.getKeyValue().getKey().toString(StandardCharsets.UTF_8))
                .value(event.getKeyValue().getValue().toString(StandardCharsets.UTF_8))
                .revision(event.getKeyValue().getModRevision())
                .build();
    }

    /** Start periodic metrics reporting */
    private void startMetricsReporting(int intervalSeconds) {
        if (metricsCollector == null || intervalSeconds <= 0) {
            return;
        }

        metricsReportingTask =
                renewalScheduler.scheduleAtFixedRate(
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

    /**
     * Build SSLContext for TLS connections This method creates a basic SSLContext that trusts all
     * certificates. For production use, you should configure proper certificate validation.
     */
    private SslContext buildSslContext() {
        try {
            return SslContextBuilder.forClient()
                    .trustManager(InsecureTrustManagerFactory.INSTANCE)
                    .build();
        } catch (Exception e) {
            log.error("Failed to build SSLContext", e);
            throw new RuntimeException("Failed to build SSLContext", e);
        }
    }

    @Override
    public void close() {
        // Stop metrics reporting
        if (metricsReportingTask != null) {
            metricsReportingTask.cancel(false);
        }

        // Stop all auto-renewal tasks
        renewalTasks.values().forEach(future -> future.cancel(false));
        renewalScheduler.shutdown();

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
