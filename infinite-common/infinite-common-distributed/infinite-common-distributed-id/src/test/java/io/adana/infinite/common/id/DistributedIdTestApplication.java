package io.adana.infinite.common.id;

import io.adana.infinite.common.dependencies.exception.BaseResponse;
import io.adana.infinite.common.dependencies.utils.JacksonUtil;
import io.adana.infinite.common.id.api.DistributedIdApi;
import io.adana.infinite.common.middleware.zookeeper.domain.ZookeeperProperties;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;

/**
 * @author sakura
 */
@Slf4j
@ActiveProfiles(profiles = "dev")
@RunWith(SpringRunner.class)
@SpringBootApplication(scanBasePackages = "io.adana.infinite.common")
@SpringBootTest(classes = DistributedIdTestApplication.class)
public class DistributedIdTestApplication {

    @Autowired
    private DistributedIdApi distributedIdApi;

    @Autowired
    private ZookeeperProperties zookeeperProperties;

    public static void main(String[] args) {
        SpringApplication.run(DistributedIdTestApplication.class, args);
        log.info("****************************************************************");
        log.info("****** INFINITE-DISTRIBUTED-ID UNIT-TESTING  SERVER START ******");
        log.info("****************************************************************");
    }

    @Test
    public void generatorId() {
        log.info("generating an unique identity with starting server....");
        BaseResponse<String> order = distributedIdApi.getNextId("order");
        log.info("response:{}", JacksonUtil.toJsonString(order));
    }

    @Test
    public void loadProperties() {
        log.info("zookeeper: {}", JacksonUtil.toJsonString(zookeeperProperties));
    }

}
