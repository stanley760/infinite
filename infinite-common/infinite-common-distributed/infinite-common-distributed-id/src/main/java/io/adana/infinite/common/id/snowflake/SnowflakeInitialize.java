package io.adana.infinite.common.id.snowflake;

import com.google.common.collect.Maps;
import io.adana.infinite.common.dependencies.domain.consts.SymbolConstant;
import io.adana.infinite.common.dependencies.exception.Asserts;
import io.adana.infinite.common.dependencies.exception.ServerException;
import io.adana.infinite.common.dependencies.utils.IpUtil;
import io.adana.infinite.common.dependencies.utils.JacksonUtil;
import io.adana.infinite.common.id.domain.LeafProperties;
import io.adana.infinite.common.id.domain.constant.LeafConstant;
import io.adana.infinite.common.id.domain.po.EndPoint;
import io.adana.infinite.common.id.domain.snowflake.vo.CurrentWorkerVO;
import io.adana.infinite.common.id.exception.DistributedIdException;
import io.adana.infinite.common.middleware.api.ZookeeperCuratorApi;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.concurrent.BasicThreadFactory;
import org.apache.curator.framework.CuratorFramework;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.data.Stat;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import javax.validation.constraints.NotNull;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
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
@Service
@RequiredArgsConstructor
public class SnowflakeInitialize {

    private final LeafProperties leafProperties;

    private final ZookeeperCuratorApi curatorApi;

    private final CuratorFramework curator;

    private final Environment environment;

    /**
     * @param key the identification's key.
     * @return {@link CurrentWorkerVO}
     * @throws Exception errors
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
            curator.start();
            Stat stat = curatorApi.checkExists(nodePath);
            CurrentWorkerVO rootNode = null;
            if (stat == null) {
                // zookeeper starup in first time.
                rootNode = createRootNode(ip, port, nodePath, filePath);
                return rootNode;
            }
            //todo
            updateByRootNode(rootNode);
            return null;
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
                .result(Boolean.TRUE)
                .build();
    }

    private void updateByRootNode(@NotNull CurrentWorkerVO workerVO) throws Exception {
        Map<String, Integer> nodeMap = Maps.newConcurrentMap();
        Map<String, String> realMap = Maps.newConcurrentMap();
        String nodePath = workerVO.getNodePath();
        List<String> childrenNode = curatorApi.getChildren(nodePath);
        Asserts.isFalse(CollectionUtils.isEmpty(childrenNode)).throwException(DistributedIdException.LOAD_CHILDREN_NODES_FAILED);
        childrenNode.forEach(node -> {
            String[] key = node.split(SymbolConstant.SYMBOL_DASH);
            realMap.put(key[0], node);
            nodeMap.put(key[0], Integer.parseInt(key[1]));
        });
        String url = String.join(SymbolConstant.SYMBOL_COLON, workerVO.getIp(), workerVO.getPort());
        Integer workerId = nodeMap.get(url);

        if (workerId != null) {

        } else {

        }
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
        // the data of endpoint
        String data = buildData(ip, port);
        Asserts.isFalse(data == null).throwException(DistributedIdException.BUILD_DATA_TO_UPLOAD_FAILED);
        // the initial value.
        int workerId = 0;
        long lastTime = 0;
        // get the address of zookeeperNode.
        // the path: /snowflake/xxx/key/forver/ip:port-
        String zkNodeAddress = curatorApi.createSpecialNode(CreateMode.PERSISTENT_SEQUENTIAL, nodePath, data);
        // assemble the object CurrentWorkerVO
        CurrentWorkerVO workerVo = CurrentWorkerVO.builder()
                .zkNodeAddress(zkNodeAddress)
                .workerId(workerId)
                .nodePath(nodePath)
                .filePath(filePath)
                .ip(ip)
                .port(port)
                .data(data)
                .lastTime(lastTime)
                .build();
        // store workerId in local disk
        storeLocalWorkerId(workerVo);
        // upload Data on schedule and the default setting value is 3 sec.
        scheduledUploadData(workerVo);

        // the flag indicate the result is successed.
        workerVo.setResult(Boolean.TRUE);
        return workerVo;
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
            curatorApi.setData(nodePath, buildData(ip, port));
            lastTime = System.currentTimeMillis();
            workerVo.setLastTime(lastTime);
        } catch (Exception e) {
            log.error("update init data error path is {} and error is {}", nodePath, e.getMessage());
            e.printStackTrace();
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
            FileUtils.writeStringToFile(file, "workerId=" + workerId, Charset.defaultCharset(), false);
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
}
