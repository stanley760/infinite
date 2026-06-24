package io.adana.infinite.framework.zookeeper.api;

import java.util.List;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.Watcher;
import org.apache.zookeeper.data.Stat;

/**
 * @author sakura
 * @description
 */
public interface ZookeeperCuratorApi {

    String createNode(String path, String data) throws Exception;

    String createSpecialNode(CreateMode nodeType, String path, String data) throws Exception;

    String createSpecialSequenceNode(CreateMode nodeType, String path, String data, Long ttl)
            throws Exception;

    Stat setData(String path, String data) throws Exception;

    Stat setDataAsync(String path, String data) throws Exception;

    void deleteNode(String path) throws Exception;

    Stat getPath(String path) throws Exception;

    byte[] getData(String path) throws Exception;

    List<String> getChildren(String path) throws Exception;

    List<String> getChildren(String path, Watcher watcher) throws Exception;

    Stat checkExists(String path) throws Exception;
}
