package io.adana.infinite.common.id.domain;

import io.adana.infinite.common.id.domain.constant.LeafConstant;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * @author sakura
 * @date 2022-12-25 20:42
 */
@Getter
@Setter
@Component
@ConfigurationProperties(LeafConstant.LEAF_PROPERTY_PREFIX_NAME)
public class LeafProperties {

    /**
     * generator's switch
     */
    private String enable;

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
     * the zookeeper's port.
     */
    @Value("${leaf.snowflake.port:}")
    private String port;

    /**
     * zookeeper's address.
     */
    @Value("${leaf.snowflake.zk.address:}")
    private String address;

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
}
