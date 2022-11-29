package io.adana.infinite.user.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.adana.infinite.common.web.domain.bo.UserBO;
import io.adana.infinite.common.web.domain.consts.CacheConstant;
import io.adana.infinite.common.web.domain.consts.SymbolConstant;
import io.adana.infinite.common.web.exception.Asserts;
import io.adana.infinite.common.web.utils.cache.RedisCache;
import io.adana.infinite.user.api.IUserService;
import io.adana.infinite.user.domain.constant.UserConstant;
import io.adana.infinite.user.domain.dto.UserPageDto;
import io.adana.infinite.user.domain.po.UserEntity;
import io.adana.infinite.user.domain.vo.UserVO;
import io.adana.infinite.user.exception.UserException;
import io.adana.infinite.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang.StringUtils;
import org.apache.dubbo.config.annotation.Service;

import java.util.Objects;
import java.util.StringJoiner;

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
public class UserServiceImpl extends ServiceImpl<UserMapper, UserEntity> implements IUserService {

    private final RedisCache redisCache;

    private final UserMapper userMapper;


    @Override
    public Boolean verifyUser(String name, String password, String salt) {
        return Boolean.FALSE;
    }

    /**
     * 根据用户名获取用户详情
     *
     * @param nickName 用户名
     * @return 用户对象
     */
    @Override
    public UserVO getUserDetail(String nickName){

        Asserts.error(StringUtils.isBlank(nickName), UserException.USER_NICK_NAME_NULL);
        StringJoiner joiner = new StringJoiner(SymbolConstant.SYMBOL_COLON)
                .add(CacheConstant.USER_PREFIX_NAME).add(nickName);
        String nickNameKey = joiner.toString();
        // TODO 采用aop注解，需要修改web中缓存
        UserVO userCache = redisCache.getCacheObj(nickNameKey);
        if (Objects.isNull(userCache)) {
            userCache = userMapper.getUserInfoByCondition(nickName);
            // 缓存为空，则重新将数据存入缓存中
            redisCache.setCacheObj(nickNameKey, userCache);
        }
        return userCache;
    }

    @Override
    public IPage<UserBO> getUserDetailPage(UserPageDto userDto) {
        // TODO sql
        return null;
    }
}
