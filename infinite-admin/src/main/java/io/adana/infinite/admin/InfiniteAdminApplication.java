package io.adana.infinite.admin;

import io.adana.infinite.framework.web.annotation.SpringDubboApplication;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;

/**
 * @author sakura
 * @description admin-management-website-api application
 */
@Slf4j
@SpringDubboApplication
public class InfiniteAdminApplication {
    public static void main(String[] args) {
        SpringApplication.run(InfiniteAdminApplication.class, args);
        log.error("****************************************************************************");
        log.error("**********************                                **********************");
        log.error("**********************                                **********************");
        log.error("**********************                                **********************");
        log.error("**********************        ADMIN SERVICE START     **********************");
        log.error("**********************                                **********************");
        log.error("**********************                                **********************");
        log.error("**********************                                **********************");
        log.error("****************************************************************************");
    }
}
