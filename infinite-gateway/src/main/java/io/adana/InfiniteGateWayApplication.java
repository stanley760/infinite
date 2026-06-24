package io.adana;

import java.net.InetAddress;
import java.net.UnknownHostException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;

@SpringBootApplication
public class InfiniteGateWayApplication {

    private static final Logger logger = LoggerFactory.getLogger(InfiniteGateWayApplication.class);

    public static void main(String[] args) throws UnknownHostException {
        ConfigurableApplicationContext context =
                SpringApplication.run(InfiniteGateWayApplication.class, args);
        Environment env = context.getEnvironment();
        String appName = env.getProperty("spring.application.name");
        String port = env.getProperty("server.port");
        String host = InetAddress.getLocalHost().getHostAddress();
        logger.info(
                "\n----------------------------------------------------------\n\t"
                        + "Application '{}' is running! Access URLs:\n\t"
                        + "Local: \t\thttp://localhost:{}\n\t"
                        + "External: \thttp://{}:{}\n\t"
                        + "Profile(s): \t{}\n----------------------------------------------------------",
                appName,
                port,
                host,
                port,
                env.getActiveProfiles().length == 0
                        ? "default"
                        : String.join(",", env.getActiveProfiles()));
    }
}
