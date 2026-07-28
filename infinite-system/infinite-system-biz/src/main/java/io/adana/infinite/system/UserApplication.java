package io.adana.infinite.system;

import io.adana.infinite.framework.rpc.annotation.SpringDubboApplication;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * @author stanley
 * @description: Global User center application
 * @date 2026-02-11 11:28
 * @version 1.0
 */
@EnableAsync
@SpringDubboApplication
public class UserApplication {
    public static void main(String[] args) {

        SpringApplication.run(UserApplication.class, args);
    }
}

