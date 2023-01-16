package io.adana.infinite.admin.service;

import io.adana.infinite.admin.domain.param.UserParam;

/**
 * @author sakura
 * @description: 系统用户相关业务调用接口层
 * @datetime 2023-01-16 10:06
 * @version: 1.0
 */
public interface UserService {

    boolean createUserInfo(UserParam userParam);
}
