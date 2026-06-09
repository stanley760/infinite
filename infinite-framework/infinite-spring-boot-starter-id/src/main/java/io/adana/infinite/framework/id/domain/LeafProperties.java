package io.adana.infinite.framework.id.domain;

import io.adana.infinite.framework.id.domain.constant.LeafConstant;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @author sakura
 * @date 2022-12-25 20:42
 */
@Getter
@Setter
@ConfigurationProperties(LeafConstant.LEAF_PROPERTY_PREFIX_NAME)
public class LeafProperties {

    /**
     * generator's switch
     */
    private Boolean enable;

    /**
     * name
     */
    private String name;

    /**
     * the switch of which enable snowflake mode or not.
     */
    @Value("${leaf.snowflake.enable:}")
    private Boolean snowflakeEnable;

    /**
     * the application port
     */
    @Value("${leaf.snowflake.port:}")
    private Integer snowflakePort;

    /**
     * the switch of segment mode is enabled or not.
     */
    @Value("${leaf.segment.enable:}")
    private Boolean segmentEnable;

    /**
     * database's url.
     */
    @Value("${leaf.jdbc.url:}")
    private String url;

    /**
     * database's username.
     */
    @Value("${leaf.jdbc.username:}")
    private String username;

    /**
     * database's password.
     */
    @Value("${leaf.jdbc.password:}")
    private String password;

    /**
     * distributed coordinator type: zookeeper or etcd
     * default is zookeeper
     */
    @Value("${leaf.coordinator.type:zookeeper}")
    private String coordinatorType;

    /**
     * etcd lease TTL in seconds for ephemeral nodes
     * only used when coordinator type is etcd
     */
    @Value("${leaf.coordinator.lease.ttl:30}")
    private Long leaseTtl;

    /**
     * Threshold in milliseconds for determining an inactive worker node.
     * If a node's last reported currentTime is older than this threshold,
     * the corresponding instance is considered offline and the node can be reclaimed.
     * Should be significantly larger than the heartbeat interval (3s) to avoid
     * false positives during temporary network hiccups.
     * Default: 30000ms (30 seconds)
     */
    @Value("${leaf.snowflake.node-expired-threshold-ms:30000}")
    private Long nodeExpiredThresholdMs;
}
