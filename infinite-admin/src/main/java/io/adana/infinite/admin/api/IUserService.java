package io.adana.infinite.admin.api;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import io.adana.infinite.admin.domain.dto.UserDto;
import io.adana.infinite.admin.domain.dto.UserPageDto;
import io.adana.infinite.admin.domain.po.UserEntity;
import io.adana.infinite.admin.domain.vo.UserVO;
import io.adana.infinite.common.web.domain.bo.UserBO;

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
     * @param userDto 用户传入参数实体
     * @return 用户对象
     */
    UserVO getUserDetail(UserDto userDto);

    /**
     * 根据查询条件获取用户列表分页数据
     *
     * @param userDto 一个或多个查询条件
     * @return {@link IPage}
     */
    IPage<UserBO> getUserDetailPage(UserPageDto userDto);
}
