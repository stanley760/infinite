package io.adana.infinite.common.dependencies.domain.po;

import io.adana.infinite.common.dependencies.domain.consts.CommonConfigConstant;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;


/**
 * @author sakura
 * @version 1.1
 * @date 2021-02-04 09:21
 * @description ZookeeperProperties
 */
@Getter
@Setter
@ConfigurationProperties(prefix = CommonConfigConstant.INFINITE_ZK_PREFIX_NAME)
public class ZookeeperProperties {

    /**
     *
     */
    private String zkServerNode;

    private String zkServerNamespace;

    /**
     * The initial value of milliseconds for the retry interval
     */
    private int baseSleepTimeMills = 5000;

    /**
     * The maximum value of milliseconds for the retry interval
     */
    private int maxSleepTimeMills = 5000;

    /**
     * Maximum number of retries
     */
    private int maxRetries = 5;

    /**
     * Session timeout in milliseconds
     */
    private int sessionTimeoutMills = 60000;

    /**
     * Connection timeout in milliseconds
     */
    private int connectTimeoutMills = 15000;

    /**
     * Distributed Listener Configuration
     * <p>
     * The timeout in milliseconds before the last job is executed
     * </p>
     */
    private long startedTimeoutMills = 60000;

}
