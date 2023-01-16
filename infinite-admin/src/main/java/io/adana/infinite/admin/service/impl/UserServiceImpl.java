package io.adana.infinite.admin.service.impl;

import io.adana.infinite.admin.domain.param.UserParam;
import io.adana.infinite.admin.service.UserService;
import io.adana.infinite.common.id.api.DistributedIdApi;
import io.adana.infinite.common.system.api.IUserApi;
import io.adana.infinite.common.system.domain.param.UserCreateParam;
import io.adana.infinite.common.web.exception.BaseResponse;
import io.adana.infinite.common.web.utils.CommonUtil;
import io.adana.infinite.common.web.utils.bean.BeanCopyConverUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * @author ywb
 * @description: 系统用户相关业务层
 * @datetime 2023-01-16 10:04
 * @version: 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final IUserApi iUserApi;

    private final DistributedIdApi distributedIdApi;

    @Override
    public boolean createUserInfo(UserParam userParam) {
        // 参数相关校验

        UserCreateParam userCreateParam = BeanCopyConverUtil.convertTo(userParam, UserCreateParam::new);
        BaseResponse<String> userNoResp = distributedIdApi.getNextId("U", "userNo");
        String userNo = CommonUtil.covert2Object(userNoResp, String.class);
        userCreateParam.setUserNo(userNo);
        return iUserApi.saveNewUser(userCreateParam);
    }
}
