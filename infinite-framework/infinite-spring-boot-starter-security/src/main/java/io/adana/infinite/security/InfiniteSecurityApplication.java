package io.adana.infinite.security;

import io.adana.infinite.framework.web.annotation.SpringDubboApplication;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;

/**
 * @author stanley
 * @version v1.0
 * @description startup class
 * @date 2023/11/05 21:46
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
