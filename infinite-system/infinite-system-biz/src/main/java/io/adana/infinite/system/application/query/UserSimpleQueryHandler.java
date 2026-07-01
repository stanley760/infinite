package io.adana.infinite.system.application.query;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.application.converter.UserResponseConverter;
import io.adana.infinite.system.infrastructure.persistence.po.dept.DepartmentEntity;
import io.adana.infinite.system.infrastructure.persistence.po.user.UserEntity;
import io.adana.infinite.system.dto.query.UserSimpleQuery;
import io.adana.infinite.system.dto.response.UserSimpleResponse;
import io.adana.infinite.system.infrastructure.mapper.DeptMapper;
import io.adana.infinite.system.infrastructure.mapper.UserMapper;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 简单用户列表查询处理器
 *
 * <p>用于下拉选项等场景，只返回基本用户信息
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserSimpleQueryHandler {

    private final UserMapper userMapper;
    private final DeptMapper deptMapper;
    private final UserResponseConverter userResponseConverter;

    /**
     * 处理简单用户列表查询
     *
     * @param query 查询条件
     * @return 简单用户列表
     */
    public List<UserSimpleResponse> handle(UserSimpleQuery query) {
        log.info("Querying simple user list with query: {}", query);

        // 构建查询条件
        QueryWrapper queryWrapper = QueryWrapper.create().where("del_flag = 0");

        // 状态筛选（默认只返回启用用户）
        if (query.getStatus() != null) {
            queryWrapper.and("status = {0}", query.getStatus());
        }

        // 部门筛选
        if (query.getDeptId() != null) {
            queryWrapper.and("dept_id = {0}", query.getDeptId());
        }

        // 查询用户列表
        List<UserEntity> users = userMapper.selectListByQuery(queryWrapper);

        if (users.isEmpty()) {
            return Collections.emptyList();
        }

        // 查询部门名称
        Set<Long> deptIds =
                users.stream()
                        .map(UserEntity::getDeptId)
                        .filter(id -> id != null)
                        .collect(Collectors.toSet());

        Map<Long, String> deptNameMap = Collections.emptyMap();
        if (!deptIds.isEmpty()) {
            List<DepartmentEntity> depts = deptMapper.selectDeptNamesByIds(List.copyOf(deptIds));
            deptNameMap =
                    depts.stream()
                            .collect(
                                    Collectors.toMap(
                                            DepartmentEntity::getId,
                                            DepartmentEntity::getDeptName));
        }

        // 转换为响应对象
        final Map<Long, String> finalDeptNameMap = deptNameMap;
        return users.stream()
                .map(
                        user ->
                                UserSimpleResponse.builder()
                                        .userId(user.getId())
                                        .userNo(user.getUserNo())
                                        .username(user.getUserName())
                                        .nickName(user.getNickName())
                                        .deptId(user.getDeptId())
                                        .deptName(finalDeptNameMap.get(user.getDeptId()))
                                        .avatar(user.getAvatar())
                                        .build())
                .collect(Collectors.toList());
    }

    /**
     * 获取所有启用的用户简单列表
     *
     * @return 用户简单列表
     */
    public List<UserSimpleResponse> getAllEnabledUsers() {
        UserSimpleQuery query = new UserSimpleQuery();
        query.setStatus(1);
        return handle(query);
    }
}
