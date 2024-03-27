package io.adana.infinite.framework.zookeeper.domain;

import io.adana.infinite.framework.zookeeper.constant.ZookeeperConstant;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author sakura
 * @version 1.1
 * @date 2021-02-04 09:21
 * @description ZookeeperProperties
 */
@Data
@Component
@ConfigurationProperties(prefix = ZookeeperConstant.INFINITE_ZK_PREFIX_NAME)
public class ZookeeperProperties implements Serializable {

    @Serial
    private static final long serialVersionUID = 4746441330430644821L;

    private Boolean enable;
    /**
     * ZooKeeper server IP list which can seperate with the character of comma
     * Include IP and port, such as: ZkNode1:2181,ZkNode2:2181
     */
    private String nodes;

    /**
     * The initial value of milliseconds for the retry interval
     */
    private int baseSleepTime = 5000;

    /**
     * The maximum value of milliseconds for the retry interval
     */
    private int maxSleepTime = 5000;

    /**
     * Maximum number of retries
     */
    private int maxRetries = 5;

    /**
     * Session timeout in milliseconds
     */
    private int sessionTimeout = 60000;

    /**
     * Connection timeout in milliseconds
     */
    private int connectTimeout = 15000;

    /**
     * Distributed Listener Configuration
     * <p>
     * The timeout in milliseconds before the last job is executed
     * </p>
     */
    private long startedTimeout = 60000;

}
