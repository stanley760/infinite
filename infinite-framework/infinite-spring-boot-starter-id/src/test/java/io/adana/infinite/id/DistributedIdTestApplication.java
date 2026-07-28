package io.adana.infinite.id;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import io.adana.infinite.framework.id.api.DistributedIdApi;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;

/**
 * @author sakura
 */
@Slf4j
@ExtendWith(SpringExtension.class)
@SpringBootApplication(scanBasePackages = "io.adana.infinite")
@SpringBootTest
@ActiveProfiles("dev")
public class DistributedIdTestApplication {

    @Autowired private DistributedIdApi distributedIdApi;

    public static void main(String[] args) {
        SpringApplication.run(DistributedIdTestApplication.class, args);
        log.info("****************************************************************");
        log.info("****** INFINITE-DISTRIBUTED-ID UNIT-TESTING  SERVER START ******");
        log.info("****************************************************************");
    }

    @Test(expected = ServerException.class)
    public void noKey() {
        BaseResponse<String> id = distributedIdApi.getNextId("");
        log.info("id:{}", id);
    }

    @Test
    public void generatorId() {
        log.info("generating an unique identity with starting server....");
        BaseResponse<String> order = distributedIdApi.getNextId("order");
        log.info("response:{}", JacksonUtil.toJsonString(order));
    }

    @Test
    public void generateMultiId() {
        BaseResponse<List<String>> user = distributedIdApi.getNextId("user", 10);
        log.info("response:{}", JacksonUtil.toJsonString(user));
    }

    @Test
    public void generateIdWithPrefix() {
        BaseResponse<String> user = distributedIdApi.getNextId("P", "product");
        log.info(JacksonUtil.toJsonString(user));
    }

    @Test
    public void generateMultiIdWithPrefix() {
        BaseResponse<List<String>> resp = distributedIdApi.getNextId("U", "user", 5);
        log.info(JacksonUtil.toJsonString(resp));
    }
}
