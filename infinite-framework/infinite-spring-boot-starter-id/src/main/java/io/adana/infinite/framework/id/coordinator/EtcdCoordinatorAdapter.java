package io.adana.infinite.framework.id.coordinator;

import io.adana.infinite.framework.etcd.api.EtcdClientApi;
import io.adana.infinite.framework.etcd.domain.KeyValue;
import lombok.RequiredArgsConstructor;

import java.util.List;

/**
 * @author sakura
 * @description Adapter for etcd to implement CoordinatorApi
 * @date 2024-02-11
 */
@RequiredArgsConstructor
public class EtcdCoordinatorAdapter implements CoordinatorApi {

    private final EtcdClientApi etcdClient;

    @Override
    public CoordinatorStat checkExists(String path) throws Exception {
        KeyValue kv = etcdClient.checkExists(path);
        return new EtcdStat(kv);
    }

    @Override
    public List<String> getChildren(String path) throws Exception {
        return etcdClient.getChildren(path);
    }

    @Override
    public String createPersistentSequential(String path, String data) throws Exception {
        // etcd uses lease for TTL, 0 means persistent
        return etcdClient.createSequentialNode(path, data, 0L);
    }

    @Override
    public byte[] getData(String path) throws Exception {
        return etcdClient.getData(path);
    }

    @Override
    public void setData(String path, String data) throws Exception {
        etcdClient.setData(path, data);
    }

    private static class EtcdStat implements CoordinatorStat {
        private final KeyValue kv;

        EtcdStat(KeyValue kv) {
            this.kv = kv;
        }

        @Override
        public boolean exists() {
            return kv != null;
        }
    }
}
