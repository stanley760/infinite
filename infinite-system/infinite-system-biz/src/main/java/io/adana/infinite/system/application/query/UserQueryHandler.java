package io.adana.infinite.system.application.query;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.dto.query.UserPageQuery;
import io.adana.infinite.system.dto.response.UserPageResponse;
import io.adana.infinite.system.dto.response.UserResponse;
import io.adana.infinite.system.infrastructure.converter.UserConverter;
import io.adana.infinite.system.infrastructure.mapper.UserMapper;
import io.adana.infinite.system.infrastructure.persistence.po.UserEntity;
import java.util.List;
import java.util.stream.Collectors;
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
    public UserPageResponse findPage(UserPageQuery query) {
        Page<UserEntity> result = userMapper.findPage(query);

        List<UserResponse> responses =
                result.getRecords().stream()
                        .map(userConverter::toResponse)
                        .collect(Collectors.toList());

        return UserPageResponse.builder()
                .pageNum((int) result.getPageNumber())
                .pageSize((int) result.getPageSize())
                .total(result.getTotalRow())
                .pages((int) result.getTotalPage())
                .records(responses)
                .build();
    }

    /** 根据ID查询用户 */
    public UserResponse findById(Long userId) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("id = ?", userId).and("del_flag = 0");
        UserEntity entity = userMapper.selectOneByQuery(queryWrapper);
        return entity != null ? userConverter.toResponse(entity) : null;
    }
}
