package io.adana.dependencies.function;

import io.adana.infinite.common.dependencies.domain.bo.UserBO;
import io.adana.infinite.common.dependencies.utils.FunctionUtils;

/**
 * @author ywb
 * @description: unit testing
 * @datetime 2022-11-16 9:51
 * @version: 1.0
 */
public class FunctionTest {

    public static void main(String[] args) {

        UserBO user = new UserBO();
        user.setId(1L);
        user.setNickName("zhangsan");
        user.setGender(0);
        Object lisi = FunctionUtils.apply(user.getGender() == 1, "lisi").callback((p) -> {
            user.setNickName(p);
            return user;
        }, (p) -> {
            user.setUserName(p);
            return user;
        });
        System.out.println(lisi);

        FunctionUtils.run(user.getId() == 1).handle(() -> user.setUserNo("NO1"), () -> user.setUserNo("NO999999"));
    }
}
