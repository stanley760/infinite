package io.adana.infinite.common.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.adana.infinite.common.system.api.IUserApi;
import io.adana.infinite.common.system.domain.constant.UserConstant;
import io.adana.infinite.common.system.domain.dto.UserDto;
import io.adana.infinite.common.system.domain.dto.UserPageDto;
import io.adana.infinite.common.system.domain.po.UserEntity;
import io.adana.infinite.common.system.domain.vo.UserVO;
import io.adana.infinite.common.system.exception.UserException;
import io.adana.infinite.common.system.mapper.UserMapper;
import io.adana.infinite.common.system.service.IUserService;
import io.adana.infinite.common.web.domain.bo.UserBO;
import io.adana.infinite.common.web.exception.Asserts;
import io.adana.infinite.common.web.utils.bean.BeanCopyConverUtil;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.apache.dubbo.config.annotation.Service;

import java.util.Objects;

/**
 * @author sakura
 * @version 1.0
 * @description <p>
 * the implement service class of user.
 * </p>
 * @date 2020/10/21 19:01
 */
@Service(version = UserConstant.SERVICE_VERSION, group = UserConstant.SERVICE_GROUP)
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, UserEntity> implements IUserService, IUserApi {

    private final UserMapper userMapper;


    @Override
    public Boolean verifyUser(String name, String password) {
        // TODO sql
        return Boolean.FALSE;
    }

    /**
     * 根据用户名获取用户详情
     *
     * @param userDto 用户传入参数
     * @return 用户对象
     */
    @Override
    public UserVO getUserDetail(UserDto userDto) {
        Asserts.error(Objects.isNull(userDto), UserException.USER_DATA_NULL);

        LambdaQueryWrapper<UserEntity> queryWrapper = new LambdaQueryWrapper<UserEntity>()
                .eq(Objects.nonNull(userDto.getId()), UserEntity::getId, userDto.getId())
                .eq(StringUtils.isNotBlank(userDto.getUserNo()), UserEntity::getUserNo, userDto.getUserNo())
                .eq(StringUtils.isNotBlank(userDto.getNickName()), UserEntity::getNickName, userDto.getNickName())
                .eq(StringUtils.isNotBlank(userDto.getEmail()), UserEntity::getEmail, userDto.getEmail())
                .eq(StringUtils.isNotBlank(userDto.getTelPhone()), UserEntity::getTelPhone, userDto.getTelPhone())
                .eq(true, UserEntity::getDelFlag, UserConstant.BIZ_DATA_VALID);

        UserEntity user = this.getOne(queryWrapper);
        return Objects.isNull(user) ? null : BeanCopyConverUtil.convertTo(user, UserVO::new);
    }

    @Override
    public IPage<UserBO> getUserDetailPage(UserPageDto userDto) {
        // TODO sql
        return null;
    }
}
