package io.adana.infinite.framework.job.elastic;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;
import org.springframework.stereotype.Component;

/**
 * @author sakura
 * @version 1.1
 * @date 2021-02-04 09:21
 * @description ElasticJobProperties
 */
@Setter
@Getter
@ConfigurationProperties(prefix = "infinite.elastic.job")
@Component
public class ElasticJobProperties<T> {

    /**
     * ZooKeeper server IP list
     * Include IP and port, such as: ZkNode1:2181,ZkNode2:2181
     */
    private String zkServerNode;

    /**
     * ZooKeeper namespace
     */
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

    /**
     * Distributed Listener Configuration
     * <p>
     * The timeout in milliseconds after the last job is executed
     * </p>
     */
    private long completedTimeoutMills = 60000;

    /**
     * Permission token to connect to ZooKeeper
     * <b>
     * no need
     * </b>
     */
    private String digest;

    /**
     * Event Tracing Configuration
     * <p>
     * The type of event tracing storage adapter
     * </p>
     * <p>
     * rdb: Event tracing storage in RDB
     * log: Event tracing storage in log
     * default: nothing to do
     * </p>
     */
    private String type;

    /**
     * Event Tracing Configuration
     * <p>
     * The object of event tracing storage adapter
     * </p>
     */
    @NestedConfigurationProperty
    private T storage;

}
