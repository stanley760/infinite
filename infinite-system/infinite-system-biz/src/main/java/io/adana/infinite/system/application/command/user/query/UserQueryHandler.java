package io.adana.infinite.system.application.command.user.query;

import com.mybatisflex.core.paginate.Page;
import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.system.dto.query.UserPageQuery;
import io.adana.infinite.system.dto.response.UserResponse;
import io.adana.infinite.system.infrastructure.converter.UserConverter;
import io.adana.infinite.system.infrastructure.mapper.UserMapper;
import io.adana.infinite.system.infrastructure.persistence.user.UserEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * CQRS 查询端 — 用户所有读操作
 *
 * <p>查询端直接使用 Mapper + PO，绕过领域模型以提升读取性能。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserQueryHandler {

    private final UserMapper userMapper;
    private final UserConverter userConverter;

    /** 分页查询用户 */
    public PageResult<UserResponse> findPage(UserPageQuery query) {
        Page<UserEntity> result = userMapper.findPage(query);
        return PageResult.of(result, userConverter::toResponse);
    }

    /** 根据ID查询用户 */
    public UserResponse findById(Long userId) {
        UserEntity entity = userMapper.selectOneById(userId);
        return entity != null ? userConverter.toResponse(entity) : null;
    }
}
