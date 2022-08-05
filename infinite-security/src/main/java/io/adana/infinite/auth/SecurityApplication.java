package io.adana.infinite.auth;

import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.cloud.client.SpringCloudApplication;

/**
 * @author admin
 * @version 1.0
 * @description
 * @date 2020/11/4 13:24
 */
@Slf4j
@EnableDubbo
@SpringCloudApplication
public class SecurityApplication {

    public static void main(String[] args) {
        SpringApplication.run(SecurityApplication.class, args);
        log.error("****************************************************************************");
        log.error("**********************                                **********************");
        log.error("**********************                                **********************");
        log.error("**********************                                **********************");
        log.error("**********************     SECURITY SERVICE START     **********************");
        log.error("**********************                                **********************");
        log.error("**********************                                **********************");
        log.error("**********************                                **********************");
        log.error("****************************************************************************");
    }
}
