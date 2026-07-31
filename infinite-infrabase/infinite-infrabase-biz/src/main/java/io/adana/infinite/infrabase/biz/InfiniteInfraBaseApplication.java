package io.adana.infinite.infrabase.biz;

import io.adana.infinite.framework.rpc.annotation.SpringDubboApplication;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;

import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-07-31 16:20
 */
@Slf4j
@SpringDubboApplication
public class InfiniteInfraBaseApplication {

    public static void main(String[] args) throws UnknownHostException {
        ConfigurableApplicationContext context =
                SpringApplication.run(InfiniteInfraBaseApplication.class, args);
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
                        External: \t\thttps://{}:{}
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
