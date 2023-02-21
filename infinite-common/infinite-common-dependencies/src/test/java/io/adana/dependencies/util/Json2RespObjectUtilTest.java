package io.adana.dependencies.util;

import cn.hutool.core.util.ReflectUtil;
import cn.hutool.http.HttpStatus;
import io.adana.infinite.common.dependencies.domain.bo.UserBO;
import io.adana.infinite.common.dependencies.domain.consts.CommonBzConstant;
import io.adana.infinite.common.dependencies.exception.BaseResponse;
import io.adana.infinite.common.dependencies.utils.CommonUtil;
import io.adana.infinite.common.dependencies.utils.Json2ObjectUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.math.NumberUtils;
import org.junit.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.lang.reflect.Field;
import java.util.*;

/**
 * @author sakura
 * @description:
 * @datetime 2023-02-21 16:28
 * @version: 1.0
 */
@Slf4j
@SpringBootTest
public class Json2RespObjectUtilTest {

    @Test
    public void covert2List() {
        BaseResponse<List<User>> response = new BaseResponse<>();
        User user = new User();
        user.setId(1L);
        user.setUserName("zhangsan");
        response.data(Collections.singletonList(user)).code(CommonBzConstant.SERVER_SUCCESS_CODE);
        List<UserBO> userList = Json2ObjectUtil.covert2List(response, UserBO.class);
        CommonUtil.requireCollectionNonEmpty(userList, "返回列表为空");
        userList.forEach(ls -> System.out.println(ls.toString()));

    }

    @Data
    class User{
        public Long id;

        public String userName;
    }
}
