package io.adana.infinite.framework.id.snowflake;

import com.google.common.collect.Maps;
import io.adana.infinite.framework.common.domain.consts.SymbolConstant;
import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.utils.IpUtil;
import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import io.adana.infinite.framework.id.domain.LeafProperties;
import io.adana.infinite.framework.id.domain.constant.LeafConstant;
import io.adana.infinite.framework.id.domain.po.EndPoint;
import io.adana.infinite.framework.id.domain.snowflake.vo.CurrentWorkerVO;
import io.adana.infinite.framework.id.exception.DistributedIdException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.concurrent.BasicThreadFactory;
import org.springframework.core.env.Environment;
import org.springframework.util.CollectionUtils;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * @author sakura
 * @description initializing to generate identification
 * @date 2023-04-16 19:06
 */
@Slf4j
@RequiredArgsConstructor
public class SnowflakeInitialize {

    private final LeafProperties leafProperties;

    private final Object curatorApi;

    private final Object curator;

    private final Environment environment;

    /**
     * construct the info for which is generating workId
     *
     * @param key the identification's key.
     * @return {@link CurrentWorkerVO}
     */
    public CurrentWorkerVO process(String key) {
        // application's name
        final String leafName = leafProperties.getName();
        // the forever node.
        final String nodePath = String.join(SymbolConstant.SYMBOL_FORWARDSLASH, LeafConstant.LEAF_FOREVER_PATH_PREFIX, leafName, key, LeafConstant.FOREVER_PATH);
        // the file's path.
        final String filePath = LeafConstant.LEAF_SYSTEM_TMP_DIR + leafName + LeafConstant.LEAF_WORKER_ID_DIR;
        // the ip adress of the current application
        String ip = IpUtil.getIp();
        // the application's port
        String port = environment.getProperty("server.port");
        // check the node is existed or not.if it isn't existed, the stat would be null.
        // otherwise, the node existed in zookeeper.
        try {
                Objects.requireNonNull(curator, DistributedIdException.CURATORFRAMEWORK_NOT_BE_NULL.getMsg());

                Object stat = invokeCuratorApi("checkExists", nodePath);
                CurrentWorkerVO rootNode = CurrentWorkerVO.builder()
                        .ip(ip)
                        .port(port)
                        .nodePath(nodePath)
                        .filePath(filePath)
                        .build();
                if (stat == null) {
                    // zookeeper starup in first time.
                    rootNode = createRootNode(ip, port, nodePath, filePath);
                } else {
                    // update workerId with the existed node.
                    updateByRootNode(rootNode);
                }
                return rootNode;
        } catch (Exception e) {
            log.error("it errors in starting zookeeper's node is ", e);
            return loadWorkerIdByFile(ip, port, nodePath, filePath);
        }
    }

    /**
     * load workerId from the file in disk.
     *
     * @param ip       ip address.
     * @param port     the port
     * @param nodePath the node's path.
     * @param filePath the file's path
     * @return {@link java.lang.Integer}
     */
    private CurrentWorkerVO loadWorkerIdByFile(String ip, String port, String nodePath, String filePath) {
        Properties properties = new Properties();
        try (InputStream is = Files.newInputStream(new File(filePath.replace("{ip}", ip).replace("{port}", port)).toPath())) {
            properties.load(is);
        } catch (IOException e) {
            log.error("load file error:", e);
            throw new ServerException(e.getMessage());
        }
        String workerId = properties.getProperty("workerId");
        Asserts.isFalse(StringUtils.isBlank(workerId)).throwException(DistributedIdException.LOAD_WORKER_ID_FROM_FILE_FAILED);
        return CurrentWorkerVO.builder()
                .ip(ip)
                .port(port)
                .nodePath(nodePath)
                .filePath(filePath)
                .lastTime(System.currentTimeMillis())
                .workerId(Integer.parseInt(workerId))
                .build();
    }

    /**
     * update for workerId
     *
     * @param workerVO the object of workerVO
     * @throws Exception errors
     */
    private void updateByRootNode(CurrentWorkerVO workerVO) throws Exception {
        // the map construct the data which the key is the node's address and
        // the value is the workerId.
        Map<String, Integer> nodeMap = Maps.newConcurrentMap();
        // the map construct the data of which the key is the node of address
        // and the value is the node.
        Map<String, String> realMap = Maps.newConcurrentMap();
        // get the path of node.
        String nodePath = workerVO.getNodePath();
        // get all children nodes from the node of given path.
        @SuppressWarnings("unchecked")
        List<String> childrenNode = (List<String>) invokeCuratorApi("getChildren", nodePath);
        Asserts.isFalse(CollectionUtils.isEmpty(childrenNode)).throwException(DistributedIdException.LOAD_CHILDREN_NODES_FAILED);
        // set the value into the map.
        childrenNode.forEach(node -> {
            String[] key = node.split(SymbolConstant.SYMBOL_DASH);
            realMap.put(key[0], node);
            nodeMap.put(key[0], Integer.parseInt(key[1]));
        });
        // get the address of the special node.
        String url = String.join(SymbolConstant.SYMBOL_COLON, workerVO.getIp(), workerVO.getPort());
        // get the workerid matching by the struct of map.
        Integer workerId = nodeMap.get(url);

        if (workerId != null) {
            // the workerid existed from the map.
            String nodeStr = realMap.get(url);
            String zkAddress = String.join(SymbolConstant.SYMBOL_FORWARDSLASH, nodePath, nodeStr);
            Asserts.isTrue(checkInitTimeStamp(zkAddress)).throwException(DistributedIdException.INIT_TIMESTAMP_CHECK_ERROR);
            workerVO.setWorkerId(workerId);
            // create node.
            scheduledUploadData(workerVO);
            // store the local file with the value of workerId
            storeLocalWorkerId(workerVO);
        } else {
            String ip = workerVO.getIp();
            String port = workerVO.getPort();

            // the workerid isn't existed in deed.
            CurrentWorkerVO workerVo = createSpecialNode(ip, port, nodePath);
            String zkNodeAddress = workerVo.getZkNodeAddress();
            String[] nodePaths = zkNodeAddress.split(SymbolConstant.SYMBOL_DASH);
            int newWorkerId = Integer.parseInt(nodePaths[1]);
            workerVO.setWorkerId(newWorkerId);
            workerVO.setZkNodeAddress(zkNodeAddress);
        }
    }

    private Boolean checkInitTimeStamp(String zkAddress) throws Exception {
        byte[] data = (byte[]) invokeCuratorApi("getData", zkAddress);
        EndPoint endPoint = parseData(new String(data));
        return endPoint.getCurrentTime() <= System.currentTimeMillis();
    }

    /**
     * create a root node if no existed in zookeeper.
     *
     * @param ip       ip address
     * @param port     application's port
     * @param nodePath the path
     * @param filePath the file path
     * @return {@link CurrentWorkerVO}
     * @throws Exception errors
     */
    private CurrentWorkerVO createRootNode(String ip, String port, String nodePath, String filePath) throws Exception {

        // the initial value.
        int workerId = 0;
        long lastTime = 0;
        // get the address of zookeeperNode.
        // the path: /snowflake/xxx/key/forver/ip:port-
        CurrentWorkerVO workerVo = createSpecialNode(ip, port, nodePath);
        // assemble the object CurrentWorkerVO
        workerVo.setWorkerId(workerId);
        workerVo.setFilePath(filePath);
        workerVo.setLastTime(lastTime);
        // store workerId in local disk
        storeLocalWorkerId(workerVo);
        // upload Data on schedule and the default setting value is 3 sec.
        scheduledUploadData(workerVo);

        // the flag indicate the result is successed.
        return workerVo;
    }

    /**
     * create the persistent node with the data
     *
     * @param ip       the ip address
     * @param port     the port
     * @param nodePath the node of given path
     * @return {@link CurrentWorkerVO}
     * @throws Exception errors
     */
    private CurrentWorkerVO createSpecialNode(String ip, String port, String nodePath) throws Exception {
        // the data of endpoint
        String data = buildData(ip, port);
        // Use reflection to get CreateMode enum
        Class<?> createModeClass = Class.forName("org.apache.zookeeper.CreateMode");
        Object persistentSequential = Enum.valueOf((Class<Enum>) createModeClass, "PERSISTENT_SEQUENTIAL");
        String zkNodeAddress = (String) invokeCuratorApi("createSpecialNode", persistentSequential, nodePath, data);

        return CurrentWorkerVO.builder()
                .zkNodeAddress(zkNodeAddress)
                .nodePath(nodePath)
                .ip(ip)
                .port(port)
                .data(data)
                .build();
    }

    /**
     * build the data
     *
     * @return {@link java.lang.String}
     */
    private String buildData(String ip, String port) {
        EndPoint endPoint = new EndPoint(ip, port, System.currentTimeMillis());
        return JacksonUtil.toJsonString(endPoint);
    }

    /**
     * parse the data
     *
     * @param data the data
     * @return {@link EndPoint}
     */
    private EndPoint parseData(String data) {
        return JacksonUtil.parseToObject(data, EndPoint.class);
    }

    /**
     * update the data and set the new value to the CurrentWorkerVO
     *
     * @param workerVo CurrentWorkerVO
     */
    private void updateNewData(CurrentWorkerVO workerVo) {
        Long lastTime = workerVo.getLastTime();
        String ip = workerVo.getIp();
        String port = workerVo.getPort();
        String nodePath = workerVo.getNodePath();
        if (System.currentTimeMillis() < lastTime) {
            return;
        }
        try {
            invokeCuratorApi("setData", nodePath, buildData(ip, port));
            lastTime = System.currentTimeMillis();
            workerVo.setLastTime(lastTime);
        } catch (Exception e) {
            log.error("update init data error path is {} and error is {}", nodePath, e.getMessage());
        }
    }

    /**
     * store workerId in local disk.
     *
     * @param workerVO the parameter's object
     */
    private void storeLocalWorkerId(CurrentWorkerVO workerVO) {
        String filePath = workerVO.getFilePath();
        String ip = workerVO.getIp();
        String port = workerVO.getPort();
        int workerId = workerVO.getWorkerId();
        File file = new File(filePath.replace("{ip}", ip).replace("{port}", port));

        boolean exists = file.exists();

        if (!exists) {
            boolean dirFlag = file.getParentFile().mkdirs();
            Asserts.isFalse(!dirFlag).throwException(DistributedIdException.MAKE_PARENT_DIRECTORY_ERROR);
            try {
                boolean newFile = file.createNewFile();
                if (newFile) {
                    writeDataToFile(workerId, file);
                }
            } catch (IOException e) {
                log.error("craete workerId conf file error", e);
                throw new ServerException(e.getMessage());
            }
        } else {
            writeDataToFile(workerId, file);
        }
    }

    /**
     * write the Data which about workerId to local file on disk.
     *
     * @param workerId the workerId
     * @param file     the Object of file
     */
    private void writeDataToFile(int workerId, File file) {
        try {
            java.nio.file.Files.writeString(file.toPath(), "workerId=" + workerId);
            log.info("the local file cache the workerId is: {}", workerId);
        } catch (IOException ex) {
            log.error("update file cache error ", ex);
        }
    }

    /**
     * 间隔3s上报zk数据
     *
     * @param workerVo the object about settings.
     */
    private void scheduledUploadData(CurrentWorkerVO workerVo) {

        ScheduledExecutorService executorService = new ScheduledThreadPoolExecutor(1,
                new BasicThreadFactory.Builder().namingPattern("schedule-upload-time").daemon(true).build());
        //每3s上报数据
        executorService.scheduleWithFixedDelay(() -> updateNewData(workerVo),
                1L, 3L, TimeUnit.SECONDS);
    }

    /**
     * Invoke curator API method by reflection to avoid compile-time dependency
     */
    private Object invokeCuratorApi(String methodName, Object... args) throws Exception {
        Class<?> apiClass = Class.forName("io.adana.infinite.framework.zookeeper.api.ZookeeperCuratorApi");
        java.lang.reflect.Method method;
        if (args.length == 1) {
            method = apiClass.getMethod(methodName, String.class);
            return method.invoke(curatorApi, args[0]);
        } else if (args.length == 3) {
            method = apiClass.getMethod(methodName, Class.forName("org.apache.zookeeper.CreateMode"), String.class, String.class);
            return method.invoke(curatorApi, args[0], args[1], args[2]);
        } else if ("setData".equals(methodName)) {
            method = apiClass.getMethod(methodName, String.class, String.class);
            return method.invoke(curatorApi, args[0], args[1]);
        }
        throw new NoSuchMethodException("Method " + methodName + " not found");
    }
}
