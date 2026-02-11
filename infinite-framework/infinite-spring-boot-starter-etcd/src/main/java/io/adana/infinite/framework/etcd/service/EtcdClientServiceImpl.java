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
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * @author sakura
 * @description etcd client service implementation
 * @date 2024-02-11
 */
@Slf4j
@Component
public class EtcdClientServiceImpl implements EtcdClientApi, AutoCloseable {

    private final Client client;
    private final KV kvClient;
    private final Lease leaseClient;
    private final Environment env;
    private final AtomicLong activeLeases;

    public EtcdClientServiceImpl(EtcdProperties properties, Environment env) {
        this.env = env;
        this.activeLeases = new AtomicLong(0);

        if (Strings.isNullOrEmpty(properties.getEndpoints())) {
            throw new IllegalArgumentException("etcd endpoints cannot be empty");
        }

        this.client = Client.builder().endpoints(properties.getEndpoints().split(",")).build();
        this.kvClient = client.getKVClient();
        this.leaseClient = client.getLeaseClient();

        log.info("etcd client initialized with endpoints: {}", properties.getEndpoints());
    }

    @Override
    public String createNode(String path, String data) throws Exception {
        checkParam(path, data);
        String formatPath = path.replaceAll("-", "_");

        ByteSequence key = ByteSequence.from(formatPath, StandardCharsets.UTF_8);
        ByteSequence value = ByteSequence.from(data, StandardCharsets.UTF_8);

        kvClient.put(key, value).get();
        log.info("Created etcd node: {}", formatPath);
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

        // Use etcd transaction to create sequential key
        ByteSequence prefixByteSeq = ByteSequence.from(prefix, StandardCharsets.UTF_8);

        // Get existing keys with this prefix to find the next sequence number
        GetOption getOption = GetOption.builder()
                .isPrefix(true)
                .build();

        CompletableFuture<GetResponse> responseFuture = kvClient.get(prefixByteSeq, getOption);

        int nextSequence = 0;
        try {
            GetResponse response = responseFuture.get();
            List<io.etcd.jetcd.KeyValue> existingKeys = response.getKvs();

            // Find the highest sequence number
            for (io.etcd.jetcd.KeyValue kv : existingKeys) {
                String keyStr = kv.getKey().toString(StandardCharsets.UTF_8);
                if (keyStr.startsWith(prefix)) {
                    String seqStr = keyStr.substring(prefix.length());
                    try {
                        int seq = Integer.parseInt(seqStr);
                        if (seq >= nextSequence) {
                            nextSequence = seq + 1;
                        }
                    } catch (NumberFormatException ignored) {
                        // Not a numeric sequence, skip
                    }
                }
            }
        } catch (InterruptedException | ExecutionException e) {
            log.error("Failed to get existing keys for prefix: {}", prefix, e);
            throw new ServerException(EtcdException.GET_DATA_FAILED.getMsg(), EtcdException.GET_DATA_FAILED.getCode(), e);
        }

        // Create the new sequential key
        String actualPath = prefix + nextSequence;
        ByteSequence key = ByteSequence.from(actualPath, StandardCharsets.UTF_8);
        ByteSequence value = ByteSequence.from(data, StandardCharsets.UTF_8);

        PutOption putOption = PutOption.DEFAULT;

        // Add lease if specified (ephemeral node)
        if (lease > 0) {
            Long leaseId = grantLease(lease);
            putOption = PutOption.builder().withLeaseId(leaseId).build();
        }

        kvClient.put(key, value, putOption).get();
        log.info("Created sequential etcd node: {}", actualPath);

        return actualPath;
    }

    @Override
    public KeyValue setData(String path, String data) throws Exception {
        Asserts.isFalse(Strings.isNullOrEmpty(path)).throwException(EtcdException.NODE_PATH_NOT_BE_EMPTY);
        Asserts.isFalse(Strings.isNullOrEmpty(data)).throwException(EtcdException.DATA_NOT_BE_EMPTY);

        ByteSequence key = ByteSequence.from(path, StandardCharsets.UTF_8);
        ByteSequence value = ByteSequence.from(data, StandardCharsets.UTF_8);

        kvClient.put(key, value).get();
        log.info("Updated etcd node: {}", path);

        return getKeyValue(path);
    }

    @Override
    public void deleteNode(String path) throws Exception {
        Asserts.isFalse(Strings.isNullOrEmpty(path)).throwException(EtcdException.NODE_PATH_NOT_BE_EMPTY);

        ByteSequence key = ByteSequence.from(path, StandardCharsets.UTF_8);
        kvClient.delete(key).get();
        log.info("Deleted etcd node: {}", path);
    }

    @Override
    public byte[] getData(String path) throws Exception {
        Asserts.isFalse(Strings.isNullOrEmpty(path)).throwException(EtcdException.NODE_PATH_NOT_BE_EMPTY);

        ByteSequence key = ByteSequence.from(path, StandardCharsets.UTF_8);
        CompletableFuture<GetResponse> future = kvClient.get(key);

        GetResponse response = future.get();
        List<io.etcd.jetcd.KeyValue> kvs = response.getKvs();

        if (kvs.isEmpty()) {
            return null;
        }

        return kvs.get(0).getValue().getBytes();
    }

    @Override
    public List<String> getChildren(String path) throws Exception {
        String prefix = path.endsWith("/") ? path : path + "/";
        ByteSequence prefixByteSeq = ByteSequence.from(prefix, StandardCharsets.UTF_8);

        GetOption getOption = GetOption.builder()
                .isPrefix(true)
                .build();

        CompletableFuture<GetResponse> future = kvClient.get(prefixByteSeq, getOption);

        GetResponse response = future.get();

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

        GetResponse response = future.get();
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

        io.etcd.jetcd.lease.LeaseGrantResponse response = future.get();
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
            leaseClient.keepAliveOnce(leaseId).get();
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

        leaseClient.revoke(leaseId).get();
        activeLeases.decrementAndGet();
        log.info("Revoked etcd lease: {}", leaseId);
    }

    private void checkParam(String path, String data) {
        Asserts.isFalse(Strings.isNullOrEmpty(path)).throwException(EtcdException.NODE_PATH_NOT_BE_EMPTY);
        Asserts.isFalse(Strings.isNullOrEmpty(data)).throwException(EtcdException.DATA_NOT_BE_EMPTY);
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
