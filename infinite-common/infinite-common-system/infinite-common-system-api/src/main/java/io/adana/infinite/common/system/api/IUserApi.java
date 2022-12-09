package io.adana.infinite.common.system.api;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.adana.infinite.common.system.domain.param.UserCreateParam;
import io.adana.infinite.common.system.domain.param.UserFuzzyQueryParam;
import io.adana.infinite.common.system.domain.param.UserPasswordUpdateParam;
import io.adana.infinite.common.system.domain.param.UserUpdateParam;
import io.adana.infinite.common.system.domain.vo.UserVO;

import javax.validation.Valid;
import java.util.List;

/**
 * @author sakura
 * @description: 系统用户公共调用接口
 * @datetime 2022-12-08 9:56
 * @version: 1.0
 */
public interface IUserApi {

    /**
     * 创建系统新用户
     *
     * @param params 传入参数
     * @return {@link java.lang.Integer}
     */
    Integer saveNewUser(@Valid UserCreateParam params);

    /**
     * 更新系统用户信息
     *
     * @param params 传入参数
     * @return {@link java.lang.Integer}
     */
    Integer updateUserById(@Valid UserUpdateParam params);

    /**
     * 更新用户最近一次登录ip
     *
     * @param id      用户id
     * @param loginIp 用户当前登录ip地址
     * @return {@link java.lang.Integer}
     */
    Integer updateUserLastLogin(Long id, String loginIp);

    /**
     * 用户修改密码
     *
     * @param params 传入参数
     * @return {@link java.lang.Boolean}
     */
    Boolean updateUserPassword(@Valid UserPasswordUpdateParam params);

    /**
     * 更新用户状态(用户锁定、 失效、恢复状态)
     *
     * @param id     用户id
     * @param status 用户状态
     * @return {@link java.lang.Boolean}
     */
    Boolean updateUserStatus(Long id, Integer status);

    /**
     * 根据用户id逻辑删除用户
     *
     * @param id 用户id
     * @return {@link java.lang.Integer}
     */
    Integer deleteUser(Long id);

    /**
     * 执行批量逻辑删除用户操作
     *
     * @param ids 用户id列表
     * @return {@link java.lang.Integer}
     */
    Integer deleteUserBatch(List<Long> ids);

    /**
     * 根据模糊条件查询系统用户
     *
     * @param params 模糊条件参数
     * @return {@link IPage}
     */
    IPage<UserVO> getUserByFuzzyCondition(@Valid UserFuzzyQueryParam params);

    /**
     * 根据用户id获取用户详情
     *
     * @param id 用户id
     * @return {@link UserVO}
     */
    UserVO getUserById(Long id);

    /**
     * 根据用户id列表获取用户详情列表
     *
     * @param ids 用户id列表
     * @return {@link java.util.List}
     */
    List<UserVO> getUserByIds(List<Long> ids);

    /**
     * 密码是否匹配
     *
     * @param resourcePwd 原始密码
     * @param destPwd     加密后密码
     * @return {@link java.lang.Boolean}
     */
    Boolean isPasswordMatch(String resourcePwd, String destPwd);
}
