package io.adana.infinite.common.system.api;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.adana.infinite.common.system.domain.constant.UserConstant;
import io.adana.infinite.common.system.domain.param.UserCreateParam;
import io.adana.infinite.common.system.domain.param.UserFuzzyQueryParam;
import io.adana.infinite.common.system.domain.param.UserPasswordUpdateParam;
import io.adana.infinite.common.system.domain.param.UserUpdateParam;
import io.adana.infinite.common.system.domain.po.UserEntity;
import io.adana.infinite.common.system.domain.vo.UserVO;
import io.adana.infinite.common.system.service.IUserService;
import lombok.RequiredArgsConstructor;
import org.apache.dubbo.config.annotation.DubboService;

import java.util.List;

/**
 * @author admin
 * @version 1.0
 * @description
 * @date 2020/10/21 18:59
 */
@RequiredArgsConstructor
@DubboService(version = UserConstant.SERVICE_VERSION, group = UserConstant.SERVICE_GROUP)
public class IUserApiService implements IUserApi {

    private final IUserService userService;

    @Override
    public Integer saveNewUser(UserCreateParam params) {
        // TODO 分布式id 美团leaf生成分布式id
        //UserEntity.builder().id().build();
        return null;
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
