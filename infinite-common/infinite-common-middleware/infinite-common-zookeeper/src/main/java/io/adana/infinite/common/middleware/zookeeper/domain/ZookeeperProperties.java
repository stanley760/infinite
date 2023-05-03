package io.adana.infinite.common.middleware.zookeeper.domain;

import io.adana.infinite.common.middleware.zookeeper.domain.constant.ZookeeperConstant;
import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * @author sakura
 * @version 1.1
 * @date 2021-02-04 09:21
 * @description ZookeeperProperties
 */
@Data
@Component
@ConfigurationProperties(prefix = ZookeeperConstant.INFINITE_ZK_PREFIX_NAME)
public class ZookeeperProperties {

    /**
     * ZooKeeper server IP list
     * Include IP and port, such as: ZkNode1:2181,ZkNode2:2181
     */
    @Value("${infinte.zookeeper.zk-server-nodes}")
    private String zkServerNode;

    /**
     * The initial value of milliseconds for the retry interval
     */
    @Value("${infinte.zookeeper.base-sleep-time}")
    private int baseSleepTimeMills = 5000;

    /**
     * The maximum value of milliseconds for the retry interval
     */
    @Value("${infinte.zookeeper.max-sleep-time}")
    private int maxSleepTimeMills = 5000;

    /**
     * Maximum number of retries
     */
    @Value("${infinte.zookeeper.max-retries}")
    private int maxRetries = 5;

    /**
     * Session timeout in milliseconds
     */
    @Value("${infinte.zookeeper.session-timeout}")
    private int sessionTimeoutMills = 60000;

    /**
     * Connection timeout in milliseconds
     */
    @Value("${infinte.zookeeper.connect-timeout}")
    private int connectTimeoutMills = 15000;

    /**
     * Distributed Listener Configuration
     * <p>
     * The timeout in milliseconds before the last job is executed
     * </p>
     */
    @Value("${infinte.zookeeper.started-timeout}")
    private long startedTimeoutMills = 60000;

}
