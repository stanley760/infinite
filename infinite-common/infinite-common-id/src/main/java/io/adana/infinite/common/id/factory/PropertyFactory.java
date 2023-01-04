package io.adana.infinite.common.id.factory;

import io.adana.infinite.common.id.domain.LeafProperties;
import io.adana.infinite.common.id.domain.constant.LeafConstant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Objects;
import java.util.Properties;


/**
 * @author sakura
 * @description:
 * @date 2023-01-04 17:30
 */
public class PropertyFactory {
    private static final Logger log = LoggerFactory.getLogger(PropertyFactory.class);

    //TODO 注释
    // ****************************
    private static final Properties PROPERTIES = new Properties();

    public static Properties getProperties() {
        return PROPERTIES;
    }
    // ****************************

    private LeafProperties leafProperties;

    public PropertyFactory(LeafProperties leafProperties) {
        this.leafProperties = leafProperties;
    }


    /**
     * assemble the config of leaf-distributed-id.
     *
     * @return {@link Properties}
     */
    public Properties snowflakeConfigs() {
        Properties properties = new Properties();
        if (Objects.isNull(leafProperties)) {
            try {
                properties.load(PropertyFactory.class.getClassLoader().getResourceAsStream("leaf.properties"));
            } catch (IOException e) {
                log.error("loading properties which happend an exception:", e);
            }
        } else {

            properties.put(LeafConstant.LEAF_NAME, leafProperties.getName());
            // snowflake mode.
            properties.put(LeafConstant.LEAF_SNOWFLAKE_ENABLE, leafProperties.getSnowflakeEnable());
            properties.put(LeafConstant.LEAF_SNOWFLAKE_PORT, leafProperties.getPort());
            properties.put(LeafConstant.LEAF_SNOWFLAKE_ZK_ADDRESS, leafProperties.getAddress());
            // segment mode.
            properties.put(LeafConstant.LEAF_SEGMENT_ENABLE, leafProperties.getSegmentEnable());
            properties.put(LeafConstant.LEAF_SEGMENT_URL, leafProperties.getUrl());
            properties.put(LeafConstant.LEAF_SEGMENT_USERNAME, leafProperties.getUsername());
            properties.put(LeafConstant.LEAF_SEGMENT_PASSWORD, leafProperties.getPassword());
        }
        return properties;
    }
}
