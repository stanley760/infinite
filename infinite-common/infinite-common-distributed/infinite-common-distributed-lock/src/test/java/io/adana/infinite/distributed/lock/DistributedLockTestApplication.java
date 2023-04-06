package io.adana.infinite.distributed.lock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = DistributedLockTestApplication.class)
@SpringBootApplication
public class DistributedLockTestApplication {

    public static void main(String[] args) {
        SpringApplication.run(DistributedLockTestApplication.class, args);
    }
}
