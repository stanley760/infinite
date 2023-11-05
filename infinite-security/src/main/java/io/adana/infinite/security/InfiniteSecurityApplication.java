package io.adana.infinite.security;

import org.springframework.boot.SpringApplication;

import io.adana.infinite.web.annotation.SpringDubboApplication;
import lombok.extern.slf4j.Slf4j;

/**
 * @description startup class
 * @author stanley
 * @date 2023/11/05 21:46
 * @version v1.0
 **/
@Slf4j
@SpringDubboApplication
public class InfiniteSecurityApplication {

    public static void main(String[] args) {
        SpringApplication.run(InfiniteSecurityApplication.class, args);
        log.error("****************************************************************************");
        log.error("**********************                                **********************");
        log.error("**********************                                **********************");
        log.error("**********************                                **********************");
        log.error("**********************      SECURITY SERVICE START    **********************");
        log.error("**********************                                **********************");
        log.error("**********************                                **********************");
        log.error("**********************                                **********************");
        log.error("****************************************************************************");
    }
}
