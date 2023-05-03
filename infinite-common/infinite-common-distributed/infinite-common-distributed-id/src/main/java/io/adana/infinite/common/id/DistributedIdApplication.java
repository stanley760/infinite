package io.adana.infinite.common.id;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * @author sakura
 */
@SpringBootApplication(scanBasePackages = {"io.adana.infinite.common.id.*", "io.adana.infinite.common.middleware.*"})
public class DistributedIdApplication {

    public static void main(String[] args) {
        SpringApplication.run(DistributedIdApplication.class, args);
    }
}
