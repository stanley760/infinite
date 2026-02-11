package io.adana.infinite.framework.id.adapter;

import io.adana.infinite.framework.etcd.api.EtcdClientApi;
import io.adana.infinite.framework.etcd.domain.KeyValue;
import io.adana.infinite.framework.zookeeper.api.ZookeeperCuratorApi;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.Watcher;
import org.apache.zookeeper.data.Stat;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @author sakura
 * @description Adapter to make etcd compatible with ZookeeperCuratorApi interface
 *              This adapter is placed in the id module to avoid circular dependencies
 * @date 2024-02-11
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(value = "leaf.coordinator.type", havingValue = "etcd")
public class EtcdToZookeeperAdapter implements ZookeeperCuratorApi {

    private final EtcdClientApi etcdClient;

    @Override
    public String createNode(String path, String data) throws Exception {
        return etcdClient.createNode(path, data);
    }

    @Override
    public String createSpecialNode(CreateMode nodeType, String path, String data) throws Exception {
        // Map ZooKeeper CreateMode to etcd lease
        long lease = 0;
        if (nodeType == CreateMode.EPHEMERAL || nodeType == CreateMode.EPHEMERAL_SEQUENTIAL) {
            // Ephemeral nodes use lease (default 30 seconds TTL)
            lease = 30L;
        }

        // Sequential nodes
        if (nodeType == CreateMode.PERSISTENT_SEQUENTIAL || nodeType == CreateMode.EPHEMERAL_SEQUENTIAL) {
            return etcdClient.createSequentialNode(path, data, lease);
        }

        // Regular persistent nodes
        return etcdClient.createNode(path, data);
    }

    @Override
    public String createSepcialSequenceNode(CreateMode nodeType, String path, String data) throws Exception {
        return createSpecialNode(nodeType, path, data);
    }

    @Override
    public Stat setData(String path, String data) throws Exception {
        etcdClient.setData(path, data);
        return new Stat();
    }

    @Override
    public Stat setDataAsync(String path, String data) throws Exception {
        return setData(path, data);
    }

    @Override
    public void deleteNode(String path) throws Exception {
        etcdClient.deleteNode(path);
    }

    @Override
    public Stat getPath(String path) throws Exception {
        KeyValue kv = etcdClient.getKeyValue(path);
        if (kv == null) {
            return null;
        }
        return convertToStat(kv);
    }

    @Override
    public byte[] getData(String path) throws Exception {
        return etcdClient.getData(path);
    }

    @Override
    public List<String> getChildren(String path) throws Exception {
        return etcdClient.getChildren(path);
    }

    @Override
    public List<String> getChildren(String path, Watcher watcher) throws Exception {
        // Note: etcd doesn't have native Watcher support like ZooKeeper
        // This is a simplified implementation
        log.warn("etcd does not support Watcher like ZooKeeper, returning children without watch");
        return etcdClient.getChildren(path);
    }

    @Override
    public Stat checkExists(String path) throws Exception {
        KeyValue kv = etcdClient.checkExists(path);
        return convertToStat(kv);
    }

    private Stat convertToStat(KeyValue kv) {
        if (kv == null) {
            return null;
        }
        Stat stat = new Stat();
        stat.setVersion(kv.getVersion() != null ? kv.getVersion().intValue() : 0);
        stat.setCversion(kv.getCreateRevision() != null ? kv.getCreateRevision().intValue() : 0);
        stat.setMtime(kv.getModRevision() != null ? kv.getModRevision() : 0);
        stat.setCzxid(kv.getCreateRevision() != null ? kv.getCreateRevision() : 0);
        stat.setMzxid(kv.getModRevision() != null ? kv.getModRevision() : 0);
        return stat;
    }
}
