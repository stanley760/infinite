package io.adana.infinite.framework.id.coordinator;

import io.adana.infinite.framework.zookeeper.api.ZookeeperCuratorApi;
import lombok.RequiredArgsConstructor;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.data.Stat;

import java.util.List;

/**
 * @author sakura
 * @description Adapter for ZooKeeper to implement CoordinatorApi
 * @date 2024-02-11
 */
@RequiredArgsConstructor
public class ZookeeperCoordinatorAdapter implements CoordinatorApi {

    private final ZookeeperCuratorApi zookeeperCuratorApi;

    @Override
    public CoordinatorStat checkExists(String path) throws Exception {
        Stat stat = zookeeperCuratorApi.checkExists(path);
        return new ZookeeperStat(stat);
    }

    @Override
    public List<String> getChildren(String path) throws Exception {
        return zookeeperCuratorApi.getChildren(path);
    }

    @Override
    public String createPersistentSequential(String path, String data) throws Exception {
        return zookeeperCuratorApi.createSpecialSequenceNode(
                org.apache.zookeeper.CreateMode.PERSISTENT_SEQUENTIAL,
                path,
                data,
                0L
        );
    }

    @Override
    public byte[] getData(String path) throws Exception {
        return zookeeperCuratorApi.getData(path);
    }

    @Override
    public String createEphemeralSequential(String path, String data, Long ttl) throws Exception {
        return zookeeperCuratorApi.createSpecialSequenceNode(CreateMode.PERSISTENT_SEQUENTIAL_WITH_TTL, path, data, ttl);
    }

    @Override
    public void setData(String path, String data) throws Exception {
        zookeeperCuratorApi.setData(path, data);
    }

    @Override
    public void deleteNode(String path) throws Exception {
        zookeeperCuratorApi.deleteNode(path);
    }

    private record ZookeeperStat(Stat stat) implements CoordinatorStat {

        @Override
        public boolean exists() {
            return stat != null;
        }
    }
}
