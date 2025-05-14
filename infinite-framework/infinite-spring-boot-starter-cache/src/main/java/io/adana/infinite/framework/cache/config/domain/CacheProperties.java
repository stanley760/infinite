package io.adana.infinite.framework.cache.config.domain;

import io.adana.infinite.framework.cache.config.constant.CacheConstant;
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
@ConfigurationProperties(prefix = CacheConstant.PREFIX)
public class CacheProperties {

    // todo
}
