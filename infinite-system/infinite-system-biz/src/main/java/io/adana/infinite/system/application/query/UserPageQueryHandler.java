package io.adana.infinite.system.application.query;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.application.converter.UserResponseConverter;
import io.adana.infinite.system.infrastructure.persistence.po.user.UserEntity;
import io.adana.infinite.system.dto.query.UserPageQuery;
import io.adana.infinite.system.dto.response.UserPageResponse;
import io.adana.infinite.system.dto.response.UserResponse;
import io.adana.infinite.system.infrastructure.converter.UserPOConverter;
import io.adana.infinite.system.infrastructure.mapper.UserMapper;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 用户分页查询处理器
 *
 * <p>CQRS查询端 - 处理用户分页查询
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserPageQueryHandler {

    private final UserMapper userMapper;
    private final UserPOConverter userPOConverter;
    private final UserResponseConverter userResponseConverter;

    /**
     * 处理用户分页查询
     *
     * @param query 分页查询条件
     * @return 分页响应
     */
    public UserPageResponse handle(UserPageQuery query) {
        log.info("Querying user page with query: {}", query);

        // 构建查询条件
        QueryWrapper queryWrapper = QueryWrapper.create().where("del_flag = 0");

        // 用户名模糊查询
        if (query.getUsername() != null && !query.getUsername().isEmpty()) {
            queryWrapper.and("user_name LIKE {0}", "%" + query.getUsername() + "%");
        }

        // 昵称模糊查询
        if (query.getNickName() != null && !query.getNickName().isEmpty()) {
            queryWrapper.and("nick_name LIKE {0}", "%" + query.getNickName() + "%");
        }

        // 手机号查询
        if (query.getPhone() != null && !query.getPhone().isEmpty()) {
            queryWrapper.and("telephone = {0}", query.getPhone());
        }

        // 邮箱查询
        if (query.getEmail() != null && !query.getEmail().isEmpty()) {
            queryWrapper.and("email = {0}", query.getEmail());
        }

        // 状态查询
        if (query.getStatus() != null) {
            queryWrapper.and("status = {0}", query.getStatus());
        }

        // 部门查询
        if (query.getDeptId() != null) {
            queryWrapper.and("dept_id = {0}", query.getDeptId());
        }

        // 排序：按创建时间倒序
        queryWrapper.orderBy("create_time", false);

        // 执行分页查询
        Page<UserEntity> page = new Page<>(query.getPageNum(), query.getPageSize());
        Page<UserEntity> result = userMapper.paginate(page, queryWrapper);

        // 转换为响应对象
        List<UserResponse> responses =
                result.getRecords().stream()
                        .map(userPOConverter::toDomain)
                        .map(userResponseConverter::toResponse)
                        .collect(Collectors.toList());

        return UserPageResponse.builder()
                .pageNum((int) result.getPageNumber())
                .pageSize((int) result.getPageSize())
                .total(result.getTotalRow())
                .pages((int) result.getTotalPage())
                .records(responses)
                .build();
    }
}
