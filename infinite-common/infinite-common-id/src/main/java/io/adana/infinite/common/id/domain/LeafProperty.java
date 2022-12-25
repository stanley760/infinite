package io.adana.infinite.common.id.domain;

import io.adana.infinite.common.id.domain.constant.IdConstant;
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
@ConfigurationProperties(IdConstant.LEAF_PROPERTY_PREFIX_NAME)
public class LeafProperty {

    @Value("${leaf.snowflake.enable:}")
    private Boolean snowflakeEnable;

    @Value("${leaf.snowflake.port:}")
    private String port;

    @Value("${leaf.snowflake.zk.address:}")
    private String address;

    private String name;

    @Value("${leaf.segment.enable:}")
    private Boolean segmentEnable;

    @Value("${leaf.jdbc.url:}")
    private String url;

    @Value("${leaf.jdbc.username:}")
    private String username;

    @Value("${leaf.jdbc.password:}")
    private String password;
}
