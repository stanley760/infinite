package io.adana.infinite.framework.etcd.api;

import io.adana.infinite.framework.etcd.domain.KeyValue;
import io.adana.infinite.framework.etcd.domain.WatchEvent;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * etcd client API - provides etcd-native operations for distributed coordination Following internet
 * company standards: clean separation, async-first, extensible
 *
 * @author sakura
 * @date 2024-02-11
 */
public interface EtcdClientApi {

    // ==================== Basic KV Operations ====================

    /**
     * Put a key-value pair into etcd
     *
     * @param key the key
     * @param value the value
     * @return CompletableFuture of the operation result
     */
    CompletableFuture<KeyValue> put(String key, String value);

    /**
     * Put a key-value pair with lease
     *
     * @param key the key
     * @param value the value
     * @param leaseId the lease ID (for ephemeral keys)
     * @return CompletableFuture of the operation result
     */
    CompletableFuture<KeyValue> putWithLease(String key, String value, long leaseId);

    /**
     * Get value by key
     *
     * @param key the key
     * @return CompletableFuture of KeyValue, null if not exists
     */
    CompletableFuture<KeyValue> get(String key);

    /**
     * Delete a key
     *
     * @param key the key to delete
     * @return CompletableFuture indicating completion
     */
    CompletableFuture<Void> delete(String key);

    /**
     * Check if a key exists
     *
     * @param key the key
     * @return CompletableFuture of true if exists
     */
    CompletableFuture<Boolean> exists(String key);

    // ==================== Prefix Operations ====================

    /**
     * Get all key-value pairs with given prefix
     *
     * @param prefix the key prefix
     * @return CompletableFuture of list of KeyValues
     */
    CompletableFuture<List<KeyValue>> getPrefix(String prefix);

    /**
     * Get all keys with given prefix (keys only, no values)
     *
     * @param prefix the key prefix
     * @return CompletableFuture of list of keys
     */
    CompletableFuture<List<String>> getKeysByPrefix(String prefix);

    /**
     * Delete all keys with given prefix
     *
     * @param prefix the key prefix
     * @return CompletableFuture indicating completion
     */
    CompletableFuture<Long> deletePrefix(String prefix);

    // ==================== Sequential Node Operations (ZooKeeper Compatibility)
    // ====================

    /**
     * Create a sequential node (compatible with ZooKeeper's PERSISTENT_SEQUENTIAL) This generates a
     * unique sequence number and appends it to the base path
     *
     * @param basePath the base path (e.g., "/workers/node-")
     * @param data the node data
     * @return CompletableFuture of the actual created path with sequence number
     */
    CompletableFuture<String> createSequentialNode(String basePath, String data);

    /**
     * Create an ephemeral sequential node (compatible with ZooKeeper's EPHEMERAL_SEQUENTIAL)
     *
     * @param basePath the base path (e.g., "/workers/node-")
     * @param data the node data
     * @param ttlSeconds TTL in seconds for the lease
     * @return CompletableFuture of the actual created path with sequence number
     */
    CompletableFuture<String> createEphemeralSequentialNode(
            String basePath, String data, long ttlSeconds);

    // ==================== Lease Management ====================

    /**
     * Grant a new lease
     *
     * @param ttlSeconds time-to-live in seconds
     * @return CompletableFuture of the lease ID
     */
    CompletableFuture<Long> grantLease(long ttlSeconds);

    /**
     * Revoke a lease
     *
     * @param leaseId the lease ID to revoke
     * @return CompletableFuture indicating completion
     */
    CompletableFuture<Void> revokeLease(long leaseId);

    /**
     * Keep a lease alive (single keep-alive)
     *
     * @param leaseId the lease ID
     * @return CompletableFuture indicating completion
     */
    CompletableFuture<Void> keepAliveOnce(long leaseId);

    /**
     * Start auto-renewal for a lease The lease will be automatically renewed until stopped or
     * revoked
     *
     * @param leaseId the lease ID
     * @return CompletableFuture of the auto-renewal task ID
     */
    CompletableFuture<String> startAutoRenewal(long leaseId);

    /**
     * Stop auto-renewal for a lease
     *
     * @param renewalTaskId the auto-renewal task ID
     * @return CompletableFuture indicating completion
     */
    CompletableFuture<Void> stopAutoRenewal(String renewalTaskId);

    // ==================== Watch Mechanism ====================

    /**
     * Watch for changes on a specific key
     *
     * @param key the key to watch
     * @param listener the event listener
     * @return CompletableFuture of the watch ID
     */
    CompletableFuture<String> watchKey(String key, Consumer<WatchEvent> listener);

    /**
     * Watch for changes on keys with a prefix
     *
     * @param prefix the key prefix to watch
     * @param listener the event listener
     * @return CompletableFuture of the watch ID
     */
    CompletableFuture<String> watchPrefix(String prefix, Consumer<WatchEvent> listener);

    /**
     * Watch for changes on a specific key with a full lifecycle listener (events, errors, closure)
     *
     * @param key the key to watch
     * @param listener the watch lifecycle listener
     * @return CompletableFuture of the watch ID
     */
    CompletableFuture<String> watchKey(String key, EtcdWatchListener listener);

    /**
     * Watch for changes on keys with a prefix with a full lifecycle listener (events, errors,
     * closure)
     *
     * @param prefix the key prefix to watch
     * @param listener the watch lifecycle listener
     * @return CompletableFuture of the watch ID
     */
    CompletableFuture<String> watchPrefix(String prefix, EtcdWatchListener listener);

    /**
     * Cancel a watch
     *
     * @param watchId the watch ID
     * @return CompletableFuture indicating completion
     */
    CompletableFuture<Void> cancelWatch(String watchId);

    // ==================== Transaction Support ====================

    /**
     * Execute a transaction (compare-and-swap operations)
     *
     * @param txn the transaction builder
     * @return CompletableFuture of the transaction result
     */
    CompletableFuture<Boolean> executeTransaction(EtcdTransaction txn);

    // ==================== Legacy Methods (for backward compatibility) ====================

}
