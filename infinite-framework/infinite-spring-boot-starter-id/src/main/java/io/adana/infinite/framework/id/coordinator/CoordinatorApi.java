package io.adana.infinite.framework.id.coordinator;

import java.util.List;

/**
 * @author sakura
 * @description Abstract coordinator interface for distributed coordination
 * This avoids compile-time dependencies on specific implementations
 * @date 2024-02-11
 */
public interface CoordinatorApi {

    /**
     * Check if a node exists
     *
     * @param path the node path
     * @return stat object or null if not exists
     */
    CoordinatorStat checkExists(String path) throws Exception;

    /**
     * Get children nodes under a path
     *
     * @param path the parent path
     * @return list of child node names
     */
    List<String> getChildren(String path) throws Exception;

    /**
     * Create a persistent sequential node
     *
     * @param path the node path
     * @param data the node data
     * @return the actual created node path
     */
    String createPersistentSequential(String path, String data) throws Exception;

    /**
     * create an ephemeral sequential node
     * (there is not an ephemeral node actually in zookeeper,
     * it stills is a persistent node with a ttl)
     *
     * @param path the node path
     * @param data the data of etcd
     * @param ttl  the milliseconds
     * @return the final path.
     */
    String createEphemeralSequential(String path, String data, Long ttl) throws Exception;

    /**
     * Get data from a node
     *
     * @param path the node path
     * @return the node data
     */
    byte[] getData(String path) throws Exception;

    /**
     * Set data for a node
     *
     * @param path the node path
     * @param data the data to set
     */
    void setData(String path, String data) throws Exception;

    /**
     * Delete a node
     *
     * @param path the node path to delete
     * @throws Exception if deletion fails
     */
    void deleteNode(String path) throws Exception;

    /**
     * Stat information for a node
     */
    interface CoordinatorStat {
        boolean exists();
    }
}
