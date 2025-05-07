package io.adana.infinite.framework.cache.config.domain;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;


/**
 * @author ywb
 * @description: the configuration of springboot in file.
 * @datetime 2025-04-21 8:58
 * @version: 1.0
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = CacheProperties.PREFIX)
public class CacheProperties {

    public static final String PREFIX = "infinite.cache";

//    /**
//     * 必须设置默认的缓存,默认default
//     */
//    private String cacheLevel = "local";

    // todo
}
