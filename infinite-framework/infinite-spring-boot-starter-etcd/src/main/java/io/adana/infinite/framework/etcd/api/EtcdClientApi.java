package io.adana.infinite.framework.etcd.api;

import io.adana.infinite.framework.etcd.domain.KeyValue;

import java.util.List;

/**
 * @author sakura
 * @description etcd client API - compatible interface for ZookeeperCuratorApi
 * @date 2024-02-11
 */
public interface EtcdClientApi {

    /**
     * Create a persistent node with the given path and data
     *
     * @param path the node path
     * @param data the node data
     * @return the actual created path
     * @throws Exception if creation fails
     */
    String createNode(String path, String data) throws Exception;

    /**
     * Create a sequential node (similar to ZooKeeper's PERSISTENT_SEQUENTIAL)
     * This will append a sequence number to the key
     *
     * @param path  the base path
     * @param data  the node data
     * @param lease lease id in seconds (0 for persistent, >0 for ephemeral)
     * @return the actual created path with sequence number
     * @throws Exception if creation fails
     */
    String createSequentialNode(String path, String data, long lease) throws Exception;

    /**
     * Set data for an existing node
     *
     * @param path the node path
     * @param data the data to set
     * @return the KeyValue after update
     * @throws Exception if update fails
     */
    KeyValue setData(String path, String data) throws Exception;

    /**
     * Delete a node
     *
     * @param path the node path
     * @throws Exception if deletion fails
     */
    void deleteNode(String path) throws Exception;

    /**
     * Get data for a node
     *
     * @param path the node path
     * @return the node data as byte array
     * @throws Exception if get fails
     */
    byte[] getData(String path) throws Exception;

    /**
     * Get all children keys under a given prefix/path
     *
     * @param path the parent path
     * @return list of child key names (without full path)
     * @throws Exception if operation fails
     */
    List<String> getChildren(String path) throws Exception;

    /**
     * Check if a node exists
     *
     * @param path the node path
     * @return the KeyValue if exists, null otherwise
     * @throws Exception if check fails
     */
    KeyValue checkExists(String path) throws Exception;

    /**
     * Get full KeyValue for a path
     *
     * @param path the node path
     * @return the KeyValue object
     * @throws Exception if get fails
     */
    KeyValue getKeyValue(String path) throws Exception;

    /**
     * Create or renew a lease
     *
     * @param ttlSeconds TTL in seconds
     * @return the lease ID
     * @throws Exception if lease creation fails
     */
    Long grantLease(long ttlSeconds) throws Exception;

    /**
     * Keep a lease alive
     *
     * @param leaseId the lease ID
     * @throws Exception if keep-alive fails
     */
    void keepAlive(Long leaseId) throws Exception;

    /**
     * Revoke a lease
     *
     * @param leaseId the lease ID
     * @throws Exception if revoke fails
     */
    void revokeLease(Long leaseId) throws Exception;
}
