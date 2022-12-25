package io.adana.infinite.common.id.snowflake;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Properties;

/**
 * todo 使用不同配置文件加载配置
 */
public class PropertyFactory {
    private static final Logger log = LoggerFactory.getLogger(PropertyFactory.class);

    private static final Properties PROPERTIES = new Properties();

    private PropertyFactory() {
        // do nothing.
    }

    //TODO 此处代码需要修改为不同类型的配置文件，如properties,yaml等进行读取
    static {
        try {
            PROPERTIES.load(PropertyFactory.class.getClassLoader().getResourceAsStream("leaf.properties"));
        } catch (IOException e) {
            log.error("loading properties which happend an exception:", e);
        }
    }

    public static Properties getProperties() {
        return PROPERTIES;
    }
}
