package io.adana.infinite.common.system.api;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.adana.infinite.common.dependencies.utils.Json2ObjectUtil;
import io.adana.infinite.common.id.api.DistributedIdApi;
import io.adana.infinite.common.system.domain.constant.UserConstant;
import io.adana.infinite.common.system.domain.enums.UserStatusEnum;
import io.adana.infinite.common.system.domain.param.UserCreateParam;
import io.adana.infinite.common.system.domain.param.UserFuzzyQueryParam;
import io.adana.infinite.common.system.domain.param.UserPasswordUpdateParam;
import io.adana.infinite.common.system.domain.param.UserUpdateParam;
import io.adana.infinite.common.system.domain.po.UserEntity;
import io.adana.infinite.common.system.domain.vo.UserVO;
import io.adana.infinite.common.system.service.IUserService;
import io.adana.infinite.common.dependencies.exception.BaseResponse;
import io.adana.infinite.common.dependencies.utils.CommonUtil;
import io.adana.infinite.common.dependencies.utils.bean.BeanCopyConverUtil;
import lombok.RequiredArgsConstructor;
import org.apache.dubbo.config.annotation.DubboService;

import java.util.List;

/**
 * @author admin
 * @version 1.0
 * @description 用户相关业务处理
 * @date 2020/10/21 18:59
 */
@RequiredArgsConstructor
@DubboService(version = UserConstant.SERVICE_VERSION, group = UserConstant.SERVICE_GROUP)
public class IUserApiService implements IUserApi {

    private final IUserService userService;

    private final DistributedIdApi distributedIdApi;

    /**
     * create a new user
     *
     * @param params 传入参数
     * @return  {@link java.lang.Boolean}
     */
    @Override
    public Boolean saveNewUser(UserCreateParam params) {
        BaseResponse<String> response = distributedIdApi.getNextId(UserConstant.SYSTEM_USER_ID_NAME);
        Long id = Json2ObjectUtil.covert2Object(response, Long.class);
        UserEntity userEntity = BeanCopyConverUtil.convertTo(params, UserEntity::new);
        userEntity.setId(id);
        // the status of a new user is setted enable in default
        userEntity.setStatus(UserStatusEnum.ENABLED.getCode());
        return userService.save(userEntity);
    }

    @Override
    public Integer updateUserById(UserUpdateParam params) {
        return null;
    }

    @Override
    public Integer updateUserLastLogin(Long id, String loginIp) {
        return null;
    }

    @Override
    public Boolean updateUserPassword(UserPasswordUpdateParam params) {
        return null;
    }

    @Override
    public Boolean updateUserStatus(Long id, Integer status) {
        return null;
    }

    @Override
    public Integer deleteUser(Long id) {
        return null;
    }

    @Override
    public Integer deleteUserBatch(List<Long> ids) {
        return null;
    }

    @Override
    public IPage<UserVO> getUserByFuzzyCondition(UserFuzzyQueryParam params) {
        return null;
    }

    @Override
    public UserVO getUserById(Long id) {
        return null;
    }

    @Override
    public List<UserVO> getUserByIds(List<Long> ids) {
        return null;
    }

    @Override
    public Boolean isPasswordMatch(String resourcePwd, String destPwd) {
        return null;
    }
}
