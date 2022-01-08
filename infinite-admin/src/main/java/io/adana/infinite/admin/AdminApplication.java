package io.adana.infinite.admin;

import io.adana.infinite.common.web.annotation.InfiniteCommonsEnableConfigs;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.cloud.client.SpringCloudApplication;
import springfox.documentation.oas.annotations.EnableOpenApi;

/**
 * @description admin-management-website-api application
 * @author sakura
 */
@EnableOpenApi
@EnableDubbo
@SpringCloudApplication
@InfiniteCommonsEnableConfigs
@Slf4j
public class AdminApplication {

    public static void main(String[] args) {
        SpringApplication.run(AdminApplication.class, args);
        log.error("**************************************");
        log.error("***                                ***");
        log.error("***                                ***");
        log.error("***      ADMIN SERVICE START       ***");
        log.error("***                                ***");
        log.error("***                                ***");
        log.error("**************************************");
    }
}
