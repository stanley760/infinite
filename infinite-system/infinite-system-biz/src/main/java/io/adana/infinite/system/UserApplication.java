package io.adana.infinite.system;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * @author stanley
 * @description: Global User center application
 * @datetime 2026-02-11 11:28
 * @version: 1.0
 */
@SpringBootApplication
@EnableAsync
public class UserApplication {
    public static void main(String[] args) {

        SpringApplication.run(UserApplication.class, args);
    }

}
