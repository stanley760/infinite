package io.adana.infinite.framework.zookeeper.service;

import io.adana.infinite.framework.common.domain.consts.SymbolConstant;
import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.common.utils.IpUtil;
import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import io.adana.infinite.framework.zookeeper.api.ZookeeperCuratorApi;
import io.adana.infinite.framework.zookeeper.exception.ZookeeperException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.api.CreateBuilder;
import org.apache.curator.framework.api.CuratorListener;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.Watcher;
import org.apache.zookeeper.data.Stat;
import org.springframework.core.env.Environment;

/**
 * @author sakura
 * @date 2023-04-14 17:30
 * @description zookeeper operations using curator.
 */
@Slf4j
@RequiredArgsConstructor
public class ZkCuratorService implements ZookeeperCuratorApi {

    private final CuratorFramework curatorFramework;

    private final Environment env;

    private static void checkParam(String path, String data) {
        Asserts.isFalse(StringUtils.isBlank(path))
                .throwException(ZookeeperException.NODE_PATH_NOT_BE_EMPTY);
        Asserts.isFalse(StringUtils.isBlank(data))
                .throwException(ZookeeperException.DATA_NOT_BE_EMPTY);
    }

    /**
     * create a new node.
     *
     * @param path the path
     * @param data the data
     * @return {@link java.lang.String}
     * @throws Exception errors
     */
    @Override
    public String createNode(String path, String data) throws Exception {
        checkParam(path, data);
        String formatPath =
                path.replaceAll(SymbolConstant.SYMBOL_DASH, SymbolConstant.SYMBOL_UNDERLINE);
        String hostAddress = IpUtil.getIp() + env.getProperty("server.port");
        String instance = hostAddress + "-";
        return curatorFramework
                .create()
                .creatingParentsIfNeeded()
                .forPath(formatPath + "/" + instance, data.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * create an out-of-order node with special type(type: PERSISTENT、EPHEMERAL) for example: path:
     * nodepath/ip:port-
     *
     * @param nodeType znode's type
     * @param path the path
     * @param data the data
     * @return {@link java.lang.String}
     * @throws Exception errors
     */
    @Override
    public String createSpecialNode(CreateMode nodeType, String path, String data)
            throws Exception {
        checkParam(path, data);
        String formatPath =
                path.replaceAll(SymbolConstant.SYMBOL_DASH, SymbolConstant.SYMBOL_UNDERLINE);
        String hostAddress =
                IpUtil.getIp() + SymbolConstant.SYMBOL_COLON + env.getProperty("server.port");
        String instance = hostAddress + "-";
        return curatorFramework
                .create()
                // if the special parent node is not existed, it would be created the parent node
                // automatically.
                .creatingParentsIfNeeded()
                // set the createMode value. for example: PERSISTENT, PERSISTENT_SEQUENTIAL,
                // EPHEMERAL, EPHEMERAL_SEQUENTIAL
                .withMode(nodeType)
                // set the data for the node of the given path.
                .forPath(formatPath + "/" + instance, data.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * create an ordered node with the special type
     *
     * @param nodeType the type
     * @param path the path
     * @param data the data
     * @return {@link java.lang.String}
     */
    @Override
    public String createSpecialSequenceNode(CreateMode nodeType, String path, String data, Long ttl)
            throws Exception {
        checkParam(path, data);
        CreateBuilder builder = curatorFramework.create();
        if (ttl != null && ttl > 0 && !nodeType.isEphemeral()) {
            builder.withTtl(ttl);
        }
        return builder.creatingParentsIfNeeded()
                .withProtection()
                .withMode(nodeType)
                .forPath(path, data.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * set value
     *
     * @param path the path
     * @param data the data
     * @return {@link org.apache.zookeeper.data.Stat}
     */
    @Override
    public Stat setData(String path, String data) throws Exception {
        // 当前节点的版本信息
        int version = 0;
        Stat stat = new Stat();
        curatorFramework.getData().storingStatIn(stat).forPath(path);
        version = stat.getVersion();
        // 如果版本信息不一致，说明当前数据被修改过，则修改失败程序报错
        curatorFramework
                .setData()
                .withVersion(version)
                .forPath(path, data.getBytes(StandardCharsets.UTF_8));
        return stat;
    }

    /**
     * set value on async
     *
     * @param path the path
     * @param data the data
     * @return {@link org.apache.zookeeper.data.Stat}
     * @throws Exception errors
     */
    @Override
    public Stat setDataAsync(String path, String data) throws Exception {
        CuratorListener listener =
                (client, event) -> {
                    // examine event for details
                };
        curatorFramework.getCuratorListenable().addListener(listener);
        return curatorFramework
                .setData()
                .inBackground()
                .forPath(path, data.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * delete node
     *
     * @param path the path
     * @throws Exception errors
     */
    @Override
    public void deleteNode(String path) throws Exception {
        // deletingChildrenIfNeeded如果有子节点一并删除
        // guaranteed必须成功比如网络抖动时造成命令失败
        curatorFramework
                .delete()
                .guaranteed()
                .deletingChildrenIfNeeded()
                .inBackground(
                        (curatorFramework, curatorEvent) -> {
                            log.info("delete node successful");
                            // {
                            //  "path":"/javacui/p1",
                            //  "resultCode":0,
                            //  "type":"DELETE"
                            // }
                            log.info(JacksonUtil.toJsonString(curatorEvent));
                        })
                .forPath(path);
    }

    /**
     * query nodes on zookeeper
     *
     * @param path the path
     * @throws Exception errors
     */
    @Override
    public Stat getPath(String path) throws Exception {
        // get the data
        byte[] data = curatorFramework.getData().forPath(path);
        log.info("the current node which the data is:{}", new String(data));

        // the stat of the node of the given path
        Stat stat = new Stat();
        curatorFramework.getData().storingStatIn(stat).forPath(path);
        log.info("the current stat:{}", JacksonUtil.toJsonString(stat));
        return stat;
    }

    /**
     * get the data of the given path.
     *
     * @param path the path
     * @return {@link byte[]}
     * @throws Exception errors
     */
    @Override
    public byte[] getData(String path) throws Exception {
        return curatorFramework.getData().forPath(path);
    }

    /**
     * check out children nodes
     *
     * @param path the path
     * @return {@link java.util.List}
     * @throws Exception errors
     */
    @Override
    public List<String> getChildren(String path) throws Exception {
        return curatorFramework.getChildren().watched().forPath(path);
    }

    /**
     * check out children nodes with a special watcher
     *
     * @param path the path
     * @param watcher This interface specifies the public interface an event handler class must
     *     implement
     * @return {@link java.util.List}
     * @throws Exception errors
     */
    @Override
    public List<String> getChildren(String path, Watcher watcher) throws Exception {
        return curatorFramework.getChildren().usingWatcher(watcher).forPath(path);
    }

    /**
     * check out the node is existed or not.
     *
     * @param path the path
     * @return {@link org.apache.zookeeper.data.Stat} a null means that it does not exist and an
     *     actual Stat object means it does exist.
     * @throws Exception errors
     */
    @Override
    public Stat checkExists(String path) throws Exception {
        return curatorFramework.checkExists().forPath(path);
    }
}
