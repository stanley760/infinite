package io.adana.infinite.user.api;

import com.baomidou.mybatisplus.extension.service.IService;
import io.adana.infinite.user.domain.po.UserEntity;
import io.adana.infinite.user.domain.vo.UserVO;

/**
 * @author admin
 * @version 1.0
 * @description
 * @date 2020/10/21 18:59
 */
public interface IUserService extends IService<UserEntity> {

    /**
     * 验证用户身份
     *
     * @param name     用户名
     * @param password 密码
     * @return true or false
     */
    Boolean verifyUser(String name, String password, String salt);

    /**
     * 根据用户名获取用户详情
     *
     * @param userName 用户名
     * @return 用户对象
     */
    UserVO getUserDetail(String userName);
}
