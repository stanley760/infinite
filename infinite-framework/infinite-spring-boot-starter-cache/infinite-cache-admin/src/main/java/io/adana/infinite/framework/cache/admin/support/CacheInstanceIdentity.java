package io.adana.infinite.framework.cache.admin.support;

import java.net.InetAddress;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;

/**
 * 应用实例身份：appName + ip:port。
 *
 * @author stanley
 */
@Slf4j
@Getter
public class CacheInstanceIdentity {

    private final String appName;
    private final String instanceId;

    public CacheInstanceIdentity(String appName, String instanceId) {
        this.appName = appName;
        this.instanceId = instanceId;
    }

    public static CacheInstanceIdentity from(Environment env) {
        String appName = env.getProperty("spring.application.name", "unknown-app");
        String port = env.getProperty("server.port", "8080");
        String ip;
        try {
            ip = InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            log.warn("resolve local ip fail, fallback to 127.0.0.1", e);
            ip = "127.0.0.1";
        }
        return new CacheInstanceIdentity(appName, ip + ":" + port);
    }
}
