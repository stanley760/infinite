package io.adana.infinite.system;

import io.adana.infinite.framework.cache.annotation.EnableMethodCache;
import io.adana.infinite.framework.rpc.annotation.SpringDubboApplication;
import java.net.InetAddress;
import java.net.UnknownHostException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;

/**
 * Global User center application
 *
 * @author stanley
 * @version 1.0
 * @date 2026-02-11 11:28
 */
@Slf4j
@SpringDubboApplication
@EnableMethodCache(basePackages = "io.adana.infinite.system")
public class InfiniteSystemApplication {
    public static void main(String[] args) throws UnknownHostException {

        ConfigurableApplicationContext context =
                SpringApplication.run(InfiniteSystemApplication.class, args);
        Environment env = context.getEnvironment();
        String appName = env.getProperty("spring.application.name");
        String port = env.getProperty("server.port");
        String host = InetAddress.getLocalHost().getHostAddress();
        log.info(
                """

                        ----------------------------------------------------------
                        \t\
                        Application '{}' is running! Access URLs:
                        \t\
                        Local: \t\thttp://localhost:{}
                        \t\
                        External: \thttps://{}:{}
                        \t\
                        Profile(s): \t{}
                        ----------------------------------------------------------""",
                appName,
                port,
                host,
                port,
                env.getActiveProfiles().length == 0
                        ? "default"
                        : String.join(",", env.getActiveProfiles()));
    }
}
