package io.adana.infinite.common.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import io.adana.infinite.common.system.domain.dto.UserDto;
import io.adana.infinite.common.system.domain.dto.UserPageDto;
import io.adana.infinite.common.system.domain.po.UserEntity;
import io.adana.infinite.common.system.domain.vo.UserVO;
import io.adana.infinite.common.dependencies.domain.bo.UserBO;

public interface IUserService extends IService<UserEntity> {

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
