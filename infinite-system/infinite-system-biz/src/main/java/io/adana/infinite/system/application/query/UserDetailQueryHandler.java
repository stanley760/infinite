package io.adana.infinite.system.application.query;

import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.system.application.converter.UserResponseConverter;
import io.adana.infinite.system.domain.exception.UserDomainException;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.entity.UserRole;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.infrastructure.persistence.po.permission.RoleEntity;
import io.adana.infinite.system.domain.repository.user.UserRepository;
import io.adana.infinite.system.dto.query.UserDetailQuery;
import io.adana.infinite.system.dto.response.UserDetailResponse;
import io.adana.infinite.system.infrastructure.mapper.DeptMapper;
import io.adana.infinite.system.infrastructure.mapper.RoleMapper;
import java.text.MessageFormat;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 用户详情查询处理器
 *
 * <p>CQRS查询端 - 处理用户详情查询
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserDetailQueryHandler {

    private final UserRepository userRepository;
    private final UserResponseConverter userResponseConverter;
    private final DeptMapper deptMapper;
    private final RoleMapper roleMapper;

    /**
     * 处理用户详情查询
     *
     * @param query 详情查询条件
     * @return 用户详情响应
     */
    public UserDetailResponse handle(UserDetailQuery query) {
        log.info("Querying user detail with query: {}", query);

        UserId userId = new UserId(query.getUserId());
        User user =
                userRepository
                        .findById(userId)
                        .orElseThrow(
                                () ->
                                        new ServerException(
                                                MessageFormat.format(
                                                        UserDomainException.USER_NOT_FOUND_ERROR
                                                                .getMsg(),
                                                        query.getUserId()),
                                                UserDomainException.USER_NOT_FOUND_ERROR
                                                        .getCode()));

        // 转换基础信息
        UserDetailResponse response = userResponseConverter.toDetailResponse(user);

        // 填充部门名称
        fillDeptName(response, user);

        // 填充角色名称列表
        fillRoleNames(response, user);

        return response;
    }

    /**
     * 根据用户ID查询用户详情
     *
     * @param userId 用户ID
     * @return 用户详情响应
     */
    public UserDetailResponse handle(Long userId) {
        return handle(new UserDetailQuery(userId));
    }

    /** 填充部门名称 */
    private void fillDeptName(UserDetailResponse response, User user) {
//        Long deptId = user.getPrimaryDeptId();
//        if (deptId != null) {
//            String deptName = deptMapper.selectDeptNameById(deptId);
//            response.setDeptName(deptName);
//        }
    }

    /** 填充角色名称列表 */
    private void fillRoleNames(UserDetailResponse response, User user) {
//        List<Long> roleIds = user.getRoles().stream().map(UserRole::getRoleId).toList();
//
//        if (roleIds.isEmpty()) {
//            response.setRoleNames(Collections.emptyList());
//            return;
//        }
//
//        List<RoleEntity> roles = roleMapper.selectRoleNamesByIds(roleIds);
//        List<String> roleNames = roles.stream().map(RoleEntity::getRoleName).toList();
//
//        response.setRoleNames(roleNames);
    }
}
