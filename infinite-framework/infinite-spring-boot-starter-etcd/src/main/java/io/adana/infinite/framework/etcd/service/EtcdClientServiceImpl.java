package io.adana.infinite.framework.etcd.service;

import com.google.common.base.Strings;
import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.utils.IpUtil;
import io.adana.infinite.framework.etcd.api.EtcdClientApi;
import io.adana.infinite.framework.etcd.domain.EtcdProperties;
import io.adana.infinite.framework.etcd.domain.KeyValue;
import io.adana.infinite.framework.etcd.exception.EtcdException;
import io.etcd.jetcd.ByteSequence;
import io.etcd.jetcd.Client;
import io.etcd.jetcd.KV;
import io.etcd.jetcd.Lease;
import io.etcd.jetcd.kv.GetResponse;
import io.etcd.jetcd.options.GetOption;
import io.etcd.jetcd.options.PutOption;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * @author sakura
 * @description etcd client service implementation
 * @date 2024-02-11
 */
@Slf4j
public class EtcdClientServiceImpl implements EtcdClientApi, AutoCloseable {

    private final Client client;
    private final KV kvClient;
    private final Lease leaseClient;
    private final Environment env;
    private final AtomicLong activeLeases;
    private final EtcdProperties.Retry retryConfig;
    private final int requestTimeoutMs;

    public EtcdClientServiceImpl(EtcdProperties properties, Environment env) {
        this.env = env;
        this.activeLeases = new AtomicLong(0);
        this.retryConfig = properties.getRetry() != null ? properties.getRetry() : new EtcdProperties.Retry();
        this.requestTimeoutMs = properties.getRequestTimeout();

        if (Strings.isNullOrEmpty(properties.getEndpoints())) {
            throw new IllegalArgumentException("etcd endpoints cannot be empty");
        }

        // 使用 EtcdProperties 中的超时配置
        this.client = Client.builder()
                .endpoints(properties.getEndpoints().split(","))
                .connectTimeout(java.time.Duration.ofMillis(properties.getConnectTimeout()))
                .build();
        this.kvClient = client.getKVClient();
        this.leaseClient = client.getLeaseClient();

        log.info("etcd client initialized with endpoints: {}, retry enabled: {}, connect timeout: {}ms, request timeout: {}ms",
                properties.getEndpoints(), retryConfig.isEnabled(), properties.getConnectTimeout(), properties.getRequestTimeout());
    }

    /**
     * Execute a CompletableFuture with retry logic for transient gRPC errors
     *
     * @param futureSupplier Supplier of the CompletableFuture to execute
     * @param operationName  Name of the operation for logging
     * @param <T>            Return type
     * @return The result of the future
     * @throws Exception if all retries are exhausted
     */
    private <T> T executeWithRetry(java.util.function.Supplier<CompletableFuture<T>> futureSupplier, String operationName) throws Exception {
        int attempt = 0;
        Exception lastException = null;
        long backoffMs = retryConfig.getInitialBackoffMs();

        while (attempt <= retryConfig.getMaxAttempts()) {
            try {
                if (attempt > 0) {
                    log.warn("Retry attempt {}/{} for operation: {}", attempt, retryConfig.getMaxAttempts(), operationName);
                    TimeUnit.MILLISECONDS.sleep(backoffMs);
                    backoffMs = Math.min(backoffMs * 2, retryConfig.getMaxBackoffMs());
                }
                // 使用配置的超时时间
                CompletableFuture<T> future = futureSupplier.get();
                return future.get(requestTimeoutMs, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ServerException("Operation interrupted: " + operationName, e);
            } catch (TimeoutException e) {
                lastException = e;
                if (retryConfig.isEnabled()) {
                    attempt++;
                    if (attempt <= retryConfig.getMaxAttempts()) {
                        log.warn("Request timeout on attempt {}/{} for operation: {}",
                                attempt, retryConfig.getMaxAttempts(), operationName);
                        continue;
                    }
                }
                log.error("Failed to execute operation: {} after {} attempts - request timeout", operationName, attempt);
                throw new ServerException("Request timeout: " + operationName, e);
            } catch (ExecutionException e) {
                lastException = e;
                Throwable cause = e.getCause();

                if (retryConfig.isEnabled() && isRetryableError(cause)) {
                    attempt++;
                    if (attempt <= retryConfig.getMaxAttempts()) {
                        log.warn("Transient gRPC error on attempt {}/{} for operation: {} - {}",
                                attempt, retryConfig.getMaxAttempts(), operationName, cause.getMessage());
                        continue;
                    }
                }
                // Non-retryable error or exhausted retries
                log.error("Failed to execute operation: {} after {} attempts", operationName, attempt, cause);
                throw new ServerException("Failed to execute: " + operationName, e);
            }
        }

        throw new ServerException("Failed to execute: " + operationName + " after " + attempt + " attempts", lastException);
    }

    /**
     * Check if the exception is a retryable gRPC error
     */
    private boolean isRetryableError(Throwable throwable) {
        if (throwable instanceof StatusRuntimeException) {
            Status.Code code = ((StatusRuntimeException) throwable).getStatus().getCode();
            return code == Status.Code.UNAVAILABLE
                    || code == Status.Code.DEADLINE_EXCEEDED
                    || code == Status.Code.INTERNAL
                    || code == Status.Code.ABORTED
                    || code == Status.Code.RESOURCE_EXHAUSTED;
        }
        return false;
    }

    @Override
    public String createNode(String path, String data) throws Exception {
        checkParam(path, data);
        String formatPath = path.replaceAll("-", "_");

        ByteSequence key = ByteSequence.from(formatPath, StandardCharsets.UTF_8);
        ByteSequence value = ByteSequence.from(data, StandardCharsets.UTF_8);

        executeWithRetry(() -> kvClient.put(key, value), "createNode: " + formatPath);
        log.debug("Created etcd node: {} with data length: {}", formatPath, data.length());
        return formatPath;
    }

    @Override
    public String createSequentialNode(String path, String data, long lease) throws Exception {
        checkParam(path, data);
        String formatPath = path.replaceAll("-", "_");

        // Get current IP and port for the prefix
        String hostAddress = IpUtil.getIp() + ":" + env.getProperty("server.port", "8080");
        String basePath = formatPath.endsWith("/") ? formatPath : formatPath + "/";
        String prefix = basePath + hostAddress + "-";

        // 使用原子操作生成唯一的序列号码，避免并发冲突
        AtomicLong sequenceGenerator = new AtomicLong(System.currentTimeMillis() % 1000000);
        int attempt = 0;
        int maxAttempts = 5;

        while (attempt < maxAttempts) {
            try {
                long sequence = sequenceGenerator.incrementAndGet();
                String actualPath = prefix + sequence;
                ByteSequence key = ByteSequence.from(actualPath, StandardCharsets.UTF_8);
                ByteSequence value = ByteSequence.from(data, StandardCharsets.UTF_8);

                PutOption putOption;

                // Add lease if specified (ephemeral node)
                if (lease > 0) {
                    Long leaseId = grantLease(lease);
                    putOption = PutOption.builder().withLeaseId(leaseId).build();
                } else {
                    putOption = PutOption.DEFAULT;
                }

                // 尝试创建节点，使用 etcd 的原子操作特性
                executeWithRetry(() -> kvClient.put(key, value, putOption), "createSequentialNode: " + actualPath);
                log.info("Created sequential etcd node: {}", actualPath);
                return actualPath;
            } catch (Exception e) {
                attempt++;
                log.warn("Attempt {}/{} failed to create sequential node: {}",
                        attempt, maxAttempts, e.getMessage());
                if (attempt >= maxAttempts) {
                    log.error("Failed to create sequential node after {} attempts", maxAttempts, e);
                    throw e;
                }
                // 短暂休眠后重试
                TimeUnit.MILLISECONDS.sleep(100);
            }
        }

        throw new ServerException("Failed to create sequential node after " + maxAttempts + " attempts");
    }

    @Override
    public KeyValue setData(String path, String data) throws Exception {
        Asserts.isFalse(Strings.isNullOrEmpty(path)).throwException(EtcdException.NODE_PATH_NOT_BE_EMPTY);
        Asserts.isFalse(Strings.isNullOrEmpty(data)).throwException(EtcdException.DATA_NOT_BE_EMPTY);

        ByteSequence key = ByteSequence.from(path, StandardCharsets.UTF_8);
        ByteSequence value = ByteSequence.from(data, StandardCharsets.UTF_8);

        executeWithRetry(() -> kvClient.put(key, value), "setData: " + path);
        log.debug("Updated etcd node: {} with data length: {}", path, data.length());

        return getKeyValue(path);
    }

    @Override
    public void deleteNode(String path) throws Exception {
        Asserts.isFalse(Strings.isNullOrEmpty(path)).throwException(EtcdException.NODE_PATH_NOT_BE_EMPTY);

        ByteSequence key = ByteSequence.from(path, StandardCharsets.UTF_8);
        executeWithRetry(() -> kvClient.delete(key), "deleteNode: " + path);
        log.debug("Deleted etcd node: {}", path);
    }

    @Override
    public byte[] getData(String path) throws Exception {
        Asserts.isFalse(Strings.isNullOrEmpty(path)).throwException(EtcdException.NODE_PATH_NOT_BE_EMPTY);

        ByteSequence key = ByteSequence.from(path, StandardCharsets.UTF_8);
        CompletableFuture<GetResponse> future = kvClient.get(key);

        GetResponse response = executeWithRetry(() -> future, "getData: " + path);
        List<io.etcd.jetcd.KeyValue> kvs = response.getKvs();

        if (kvs.isEmpty()) {
            return null;
        }

        return kvs.isEmpty() ? null : kvs.get(0).getValue().getBytes();
    }

    @Override
    public List<String> getChildren(String path) throws Exception {
        String prefix = path.endsWith("/") ? path : path + "/";
        ByteSequence prefixByteSeq = ByteSequence.from(prefix, StandardCharsets.UTF_8);

        GetOption getOption = GetOption.builder()
                .isPrefix(true)
                .build();

        CompletableFuture<GetResponse> future = kvClient.get(prefixByteSeq, getOption);

        GetResponse response = executeWithRetry(() -> future, "getChildren: " + path);

        return response.getKvs().stream()
                .map(kv -> kv.getKey().toString(StandardCharsets.UTF_8))
                .map(key -> {
                    // Remove the prefix and return just the child name
                    if (key.startsWith(prefix)) {
                        return key.substring(prefix.length());
                    }
                    return key;
                })
                .collect(Collectors.toList());
    }

    @Override
    public KeyValue checkExists(String path) throws Exception {
        return getKeyValue(path);
    }

    @Override
    public KeyValue getKeyValue(String path) throws Exception {
        Asserts.isFalse(Strings.isNullOrEmpty(path)).throwException(EtcdException.NODE_PATH_NOT_BE_EMPTY);

        ByteSequence key = ByteSequence.from(path, StandardCharsets.UTF_8);
        CompletableFuture<GetResponse> future = kvClient.get(key);

        GetResponse response = executeWithRetry(() -> future, "getKeyValue: " + path);
        List<io.etcd.jetcd.KeyValue> kvs = response.getKvs();

        if (kvs.isEmpty()) {
            return null;
        }

        return convertToKeyValue(kvs.get(0));
    }

    @Override
    public Long grantLease(long ttlSeconds) throws Exception {
        CompletableFuture<io.etcd.jetcd.lease.LeaseGrantResponse> future =
                leaseClient.grant(ttlSeconds);

        io.etcd.jetcd.lease.LeaseGrantResponse response = executeWithRetry(() -> future, "grantLease: " + ttlSeconds + "s");
        long leaseId = response.getID();

        log.info("Granted etcd lease: {} with TTL: {}s", leaseId, ttlSeconds);
        return leaseId;
    }

    @Override
    public void keepAlive(Long leaseId) throws Exception {
        if (leaseId == null || leaseId == 0L) {
            return;
        }

        try {
            // Use the keepAliveOnce method for simple keep-alive
            executeWithRetry(() -> leaseClient.keepAliveOnce(leaseId), "keepAlive: " + leaseId);
            activeLeases.incrementAndGet();
            log.debug("Keep-alive for etcd lease: {}", leaseId);
        } catch (Exception e) {
            log.error("Failed to keep-alive for lease: {}", leaseId, e);
            throw new ServerException(EtcdException.LEASE_FAILED.getMsg(), EtcdException.LEASE_FAILED.getCode(), e);
        }
    }

    @Override
    public void revokeLease(Long leaseId) throws Exception {
        if (leaseId == null || leaseId == 0L) {
            return;
        }

        try {
            executeWithRetry(() -> leaseClient.revoke(leaseId), "revokeLease: " + leaseId);
            activeLeases.decrementAndGet();
            log.info("Revoked etcd lease: {}", leaseId);
        } catch (Exception e) {
            log.error("Failed to revoke lease: {}", leaseId, e);
            // 即使 revoke 失败，也尝试减少计数，避免内存泄漏
            activeLeases.decrementAndGet();
            throw e;
        }
    }

    private void checkParam(String path, String data) {
        Asserts.isFalse(Strings.isNullOrEmpty(path)).throwException(EtcdException.NODE_PATH_NOT_BE_EMPTY);
        Asserts.isFalse(Strings.isNullOrEmpty(data)).throwException(EtcdException.DATA_NOT_BE_EMPTY);
    }

    private KeyValue convertToKeyValue(io.etcd.jetcd.KeyValue kv) {
        if (kv == null) {
            return null;
        }
        try {
            return KeyValue.builder()
                    .key(kv.getKey() != null ? kv.getKey().toString(StandardCharsets.UTF_8) : null)
                    .value(kv.getValue() != null ? kv.getValue().toString(StandardCharsets.UTF_8) : null)
                    .revision(kv.getModRevision())
                    .createRevision(kv.getCreateRevision())
                    .modRevision(kv.getModRevision())
                    .version(kv.getVersion())
                    .lease(kv.getLease())
                    .build();
        } catch (Exception e) {
            log.error("Failed to convert etcd KeyValue to domain KeyValue", e);
            return null;
        }
    }

    @Override
    public void close() {
        if (leaseClient != null) {
            leaseClient.close();
        }
        if (kvClient != null) {
            kvClient.close();
        }
        if (client != null) {
            client.close();
        }
        log.info("etcd client closed");
    }
}
