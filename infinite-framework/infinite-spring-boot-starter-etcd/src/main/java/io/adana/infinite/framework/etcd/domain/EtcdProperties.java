package io.adana.infinite.framework.etcd.domain;

import io.adana.infinite.framework.etcd.constant.EtcdConstant;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author sakura
 * @description etcd configuration properties
 * @date 2024-02-11
 */
@Data
@Component
@ConfigurationProperties(prefix = EtcdConstant.INFINITE_ETCD_PREFIX_NAME)
public class EtcdProperties implements Serializable {

    @Serial
    private static final long serialVersionUID = 4746441330430644822L;

    /**
     * Enable etcd client
     */
    private Boolean enable = false;

    /**
     * etcd server endpoints
     * Example: <a href="http://localhost:2379,http://localhost:2380,http://localhost:2381">...</a>
     */
    private String endpoints;

    /**
     * Connection timeout in milliseconds
     */
    private int connectTimeout = 5000;

    /**
     * Request timeout in milliseconds
     */
    private int requestTimeout = 5000;

    /**
     * Idle timeout in milliseconds
     */
    private int idleTimeout = 30000;

    /**
     * Enable SSL/TLS
     */
    private Boolean sslEnabled = false;

    /**
     * Authority for authentication (username:password)
     */
    private String authority;

    /**
     * Lease TTL for ephemeral nodes in seconds
     */
    private long leaseTtl = 30L;
}
