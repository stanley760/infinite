package io.adana.infinite.framework.cache.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * @author ywb
 * @description: the configuration of springboot in file.
 * @datetime 2025-04-21 8:58
 * @version: 1.0
 */
@Data
@Component
@ConfigurationProperties(prefix = "infinite.cache")
public class CacheProperties {



    private Map<String, CacheConfig> configs = new HashMap<>();

}
