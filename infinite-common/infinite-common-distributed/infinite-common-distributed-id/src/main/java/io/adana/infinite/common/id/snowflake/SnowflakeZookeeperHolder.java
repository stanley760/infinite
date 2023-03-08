package io.adana.infinite.common.id.snowflake;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Maps;
import io.adana.infinite.common.dependencies.domain.consts.SymbolConstant;
import io.adana.infinite.common.dependencies.exception.Asserts;
import io.adana.infinite.common.id.domain.LeafProperties;
import io.adana.infinite.common.id.exception.IdGenerationException;
import lombok.Getter;
import lombok.Setter;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.concurrent.BasicThreadFactory;
import org.apache.curator.RetryPolicy;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.RetryUntilElapsed;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.data.Stat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * @author sakura
 */
@Setter
@Getter
public class SnowflakeZookeeperHolder {
    private static final Logger LOGGER = LoggerFactory.getLogger(SnowflakeZookeeperHolder.class);
    /**
     * 保存自身的key  ip:port-000000001
     */
    private String zkAddressNode = null;
    /**
     * 保存自身的key ip:port
     */
    private String listenAddress;
    private int workerId;
    private final String ip;
    private final String port;
    private final String connectionString;
    private long lastUpdateTime;

    private LeafProperties leafProperties;

    public SnowflakeZookeeperHolder(String ip, String port, String connectionString, LeafProperties leafProperties) {
        this.ip = ip;
        this.port = port;
        this.listenAddress = ip + ":" + port;
        this.connectionString = connectionString;
        this.leafProperties = leafProperties;
    }

    /**
     * 程序初始化
     *
     * @return {@link java.lang.Boolean}
     */
    public Boolean init(String key) {
        //保存所有数据持久的节点
        final String foreverPath = "/snowflake/" + leafProperties.getName() + SymbolConstant.SYMBOL_FORWARDSLASH + key + "/forever";
        final String propPath = System.getProperty("java.io.tmpdir") + File.separator + leafProperties.getName() + "/leafconf/{port}/workerId.properties";
        try {
            CuratorFramework curator = createWithOptions(connectionString,
                    new RetryUntilElapsed(1000, 4));
            curator.start();
            Stat stat = curator.checkExists().forPath(foreverPath);
            if (stat == null) {
                //不存在根节点,机器第一次启动,创建/snowflake/ip:port-000000000,并上传数据
                zkAddressNode = createNode(curator, foreverPath);
                //worker id 默认是0
                updateLocalWorkerId(workerId, propPath);
                //定时上报本机时间给forever节点
                scheduledUploadData(curator, zkAddressNode);
                return true;
            } else {
                //ip:port->00001
                Map<String, Integer> nodeMap = Maps.newHashMap();
                //ip:port->(ipport-000001)
                Map<String, String> realNode = Maps.newHashMap();
                //存在根节点,先检查是否有属于自己的根节点
                List<String> nodes = curator.getChildren().forPath(foreverPath);
                for (String node : nodes) {
                    String[] nodeKey = node.split("-");
                    realNode.put(nodeKey[0], node);
                    nodeMap.put(nodeKey[0], Integer.parseInt(nodeKey[1]));
                }
                Integer workerid = nodeMap.get(listenAddress);
                if (workerid != null) {
                    //有自己的节点,zk_AddressNode=ip:port
                    zkAddressNode = foreverPath + "/" + realNode.get(listenAddress);
                    //启动worder时使用会使用
                    workerId = workerid;
                    Asserts.isFalse(!checkInitTimeStamp(curator, zkAddressNode)).throwException(IdGenerationException.INIT_TIMESTAMP_CHECK_ERROR);
                    //准备创建临时节点
                    doService(curator);
                    updateLocalWorkerId(workerId, propPath);
                    LOGGER.info("[Old NODE]find forever node have this endpoint ip-{} port-{} workid-{} childnode and start SUCCESS", ip, port, workerId);
                } else {
                    //表示新启动的节点,创建持久节点 ,不用check时间
                    String newNode = createNode(curator, foreverPath);
                    zkAddressNode = newNode;
                    String[] nodeKey = newNode.split("-");
                    workerId = Integer.parseInt(nodeKey[1]);
                    doService(curator);
                    updateLocalWorkerId(workerId, propPath);
                    LOGGER.info("[New NODE]can not find node on forever node that endpoint ip-{} port-{} workid-{},create own node on forever node and start SUCCESS ", ip, port, workerId);
                }
            }
        } catch (Exception e) {
            LOGGER.error("Start node ERROR", e);
            try (FileInputStream fis = new FileInputStream(propPath.replace("{port}", port + ""))) {
                Properties properties = new Properties();
                properties.load(fis);
                workerId = Integer.parseInt(properties.getProperty("workerId"));
                LOGGER.warn("START FAILED ,use local node file properties workerID-{}", workerId);
            } catch (Exception e1) {
                LOGGER.error("Read file error ", e1);
                return false;
            }
        }
        return true;
    }

    private void doService(CuratorFramework curator) {
        // /snowflake_forever/ip:port-000000001
        scheduledUploadData(curator, zkAddressNode);
    }

    /**
     * 间隔3s上报zk数据
     *
     * @param curator       zk客户端操作框架
     * @param zkAddressNode zk地址节点
     */
    private void scheduledUploadData(final CuratorFramework curator, final String zkAddressNode) {

        ScheduledExecutorService executorService = new ScheduledThreadPoolExecutor(1,
                new BasicThreadFactory.Builder().namingPattern("schedule-upload-time").daemon(true).build());

        //每3s上报数据
        executorService.scheduleWithFixedDelay(() -> updateNewData(curator, zkAddressNode),
                1L, 3L, TimeUnit.SECONDS);
    }

    /**
     * 检查初始化时间戳
     *
     * @param curator       zk客户端操作框架
     * @param zkAddressNode zk地址节点
     * @return {@link java.lang.Boolean}
     */
    private boolean checkInitTimeStamp(CuratorFramework curator, String zkAddressNode) throws Exception {
        byte[] bytes = curator.getData().forPath(zkAddressNode);
        Endpoint endPoint = deBuildData(new String(bytes));
        //该节点的时间不能小于最后一次上报的时间
        return endPoint.getTimestamp() <= System.currentTimeMillis();
    }

    /**
     * 创建持久顺序节点 ,并把节点数据放入 value
     *
     * @param curator zookeeper操作框架
     * @return {@link java.lang.String}
     */
    private String createNode(CuratorFramework curator, String foreverPath) throws Exception {

            return curator.create().creatingParentsIfNeeded()
                    .withMode(CreateMode.PERSISTENT_SEQUENTIAL)
                    .forPath(foreverPath + "/" + listenAddress + "-", buildData().getBytes());

    }

    /**
     * zk更新数据
     *
     * @param curator   zk操作客户端
     * @param path  路径
     */
    private void updateNewData(CuratorFramework curator, String path) {
        try {
            if (System.currentTimeMillis() < lastUpdateTime) {
                return;
            }
            curator.setData().forPath(path, buildData().getBytes());
            lastUpdateTime = System.currentTimeMillis();
        } catch (Exception e) {
            LOGGER.info("update init data error path is {} error is {}", path, e);
        }
    }

    /**
     * 构建需要上传的数据
     *
     * @return {@link java.lang.String}
     */
    private String buildData() throws JsonProcessingException {
        Endpoint endpoint = new Endpoint(ip, port, System.currentTimeMillis());
        ObjectMapper mapper = new ObjectMapper();
        return mapper.writeValueAsString(endpoint);
    }

    /**
     * 分解构建数据
     *
     * @param json 传入json字符串
     * @return {@link Endpoint}
     */
    private Endpoint deBuildData(String json) throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        return mapper.readValue(json, Endpoint.class);
    }

    /**
     * 在节点文件系统上缓存一个workid值,zk失效,机器重启时保证能够正常启动
     *
     * @param workerId workid值
     */
    private void updateLocalWorkerId(int workerId, String propPath) {
        File leafConfFile = new File(propPath.replace("{port}", port));
        boolean exists = leafConfFile.exists();
        LOGGER.info("file exists status is {}", exists);
        if (exists) {
            try {
                FileUtils.writeStringToFile(leafConfFile, "workerId=" + workerId, false);
                LOGGER.info("update file cache workerId is {}", workerId);
            } catch (IOException e) {
                LOGGER.error("update file cache error ", e);
            }
        } else {
            //不存在文件,父目录页肯定不存在
            try {
                boolean mkdirs = leafConfFile.getParentFile().mkdirs();
                LOGGER.info("init local file cache create parent dis status is {}, worker id is {}", mkdirs, workerId);
                if (mkdirs) {
                    if (leafConfFile.createNewFile()) {
                        FileUtils.writeStringToFile(leafConfFile, "workerId=" + workerId, false);
                        LOGGER.info("local file cache workerId is {}", workerId);
                    }
                } else {
                    LOGGER.warn("create parent dir error===");
                }
            } catch (IOException e) {
                LOGGER.warn("craete workerId conf file error", e);
            }
        }
    }

    /**
     * 给定默认参数
     *
     * @param connectionString    连接zk服务节点列表
     * @param retryPolicy         重试策略
     * @return {@link CuratorFramework}
     */
    private CuratorFramework createWithOptions(String connectionString, RetryPolicy retryPolicy) {
        return CuratorFrameworkFactory.builder()
                .connectString(connectionString)
                .retryPolicy(retryPolicy)
                .connectionTimeoutMs(10000)
                .sessionTimeoutMs(6000)
                .build();
    }

    /**
     * 上报数据结构
     */
    static class Endpoint {
        private String ip;
        private String port;
        private long timestamp;


        public Endpoint() {
            // do nothings.
        }
        public Endpoint(String ip, String port, long timestamp) {
            this.ip = ip;
            this.port = port;
            this.timestamp = timestamp;
        }

        public String getIp() {
            return ip;
        }

        public void setIp(String ip) {
            this.ip = ip;
        }

        public String getPort() {
            return port;
        }

        public void setPort(String port) {
            this.port = port;
        }

        public long getTimestamp() {
            return timestamp;
        }

        public void setTimestamp(long timestamp) {
            this.timestamp = timestamp;
        }
    }

}
