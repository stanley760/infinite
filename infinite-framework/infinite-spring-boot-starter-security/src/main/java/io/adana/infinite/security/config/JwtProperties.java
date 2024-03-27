package io.adana.infinite.security.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * @author sakura
 * @description: recover the default settings infos
 * @datetime 2023-02-08 17:30
 * @version: 1.0
 */
@Data
@Component
@ConfigurationProperties(prefix = "infinite.jwt")
public class JwtProperties {

    /**
     * secret key
     */
    private String secret;
    /**
     * expire date [the unit in seconds.]
     */
    private Long expiration;
    /**
     * token header.
     */
    private String header;


}
