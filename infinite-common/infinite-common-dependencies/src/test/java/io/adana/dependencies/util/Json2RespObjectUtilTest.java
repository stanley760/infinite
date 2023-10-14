package io.adana.dependencies.util;

import io.adana.infinite.common.dependencies.domain.consts.CommonBzConstant;
import io.adana.infinite.common.dependencies.exception.BaseResponse;
import io.adana.infinite.common.dependencies.utils.CommonUtil;
import io.adana.infinite.common.dependencies.utils.Json2ObjectUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Collections;
import java.util.List;

/**
 * @author sakura
 * @description:
 * @datetime 2023-02-21 16:28
 * @version: 1.0
 */
@Slf4j
@SpringBootTest
class Json2RespObjectUtilTest {

    @Test
    void covert2List() {
        BaseResponse<List<User>> response = new BaseResponse<>();
        User user = new User();
        user.setId(1L);
        user.setUserName("zhangsan");
        response.data(Collections.singletonList(user)).code(CommonBzConstant.SERVER_SUCCESS_CODE);
        List<UserBO> userList = Json2ObjectUtil.covert2List(response, UserBO.class);
        CommonUtil.requireCollectionNonEmpty(userList, "返回列表为空");
        userList.forEach(ls -> System.out.println(ls.toString()));

    }

    @Test
    void covert2ObjTest() {
        BaseResponse<String> response = new BaseResponse<String>().data("11231313123131312").msg("success");
        String data = Json2ObjectUtil.covert2Object(response, String.class);
        log.info("data: {}", data);
    }

    @Data
    static class User {
        public Long id;

        public String userName;
    }

    @Data
    static class UserBO {
        public Long id;

        public String user;
    }
}
