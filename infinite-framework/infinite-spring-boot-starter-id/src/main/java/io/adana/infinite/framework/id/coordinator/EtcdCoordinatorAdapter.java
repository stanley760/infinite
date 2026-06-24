package io.adana.infinite.framework.id.coordinator;

import io.adana.infinite.framework.etcd.api.EtcdClientApi;
import io.adana.infinite.framework.etcd.domain.KeyValue;
import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.RequiredArgsConstructor;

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
        // Call new async API and block for result
        KeyValue kv =
                etcdClient
                        .exists(path)
                        .thenApply(exists -> exists ? etcdClient.get(path).join() : null)
                        .get();
        return new EtcdStat(kv);
    }

    @Override
    public List<String> getChildren(String path) throws Exception {
        // Call new async API and block for result
        String prefix = path.endsWith("/") ? path : path + "/";
        return etcdClient.getKeysByPrefix(prefix).get();
    }

    @Override
    public String createPersistentSequential(String path, String data) throws Exception {
        // Call new async API and block for result
        // etcd uses lease for TTL, 0 means persistent
        return etcdClient.createSequentialNode(path, data).get();
    }

    @Override
    public String createEphemeralSequential(String path, String data, Long ttl) throws Exception {
        return etcdClient.createEphemeralSequentialNode(path, data, ttl).get();
    }

    @Override
    public byte[] getData(String path) throws Exception {
        // Call new async API and block for result
        KeyValue kv = etcdClient.get(path).get();
        return kv != null && kv.getValue() != null
                ? kv.getValue().getBytes(StandardCharsets.UTF_8)
                : null;
    }

    @Override
    public void setData(String path, String data) throws Exception {
        // Call new async API and block for result
        etcdClient.put(path, data).get();
    }

    @Override
    public void deleteNode(String path) throws Exception {
        etcdClient.delete(path).get();
    }

    private record EtcdStat(KeyValue kv) implements CoordinatorStat {

        @Override
        public boolean exists() {
            return kv != null;
        }
    }
}
