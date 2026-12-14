package io.adana.infinite.system.application.command.user;

import io.adana.infinite.framework.common.domain.enums.UserTypeEnum;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.data.permission.util.DataPermissionUtils;
import io.adana.infinite.security.util.SecurityFrameworkUtil;
import io.adana.infinite.system.application.command.dept.query.DeptQueryHandler;
import io.adana.infinite.system.application.command.post.query.PostQueryHandler;
import io.adana.infinite.system.application.command.tenant.query.TenantQueryHandler;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.domain.service.UserDomainService;
import io.adana.infinite.system.dto.enums.UserStatusEnum;
import io.adana.infinite.system.dto.enums.UserStatusOperationEnum;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * CQRS 命令端 — 用户所有写操作
 *
 * <p>所有写操作在校验阶段统一关闭数据权限（{@link DataPermissionUtils#executeIgnore}），避免操作者仅有部分数据权限时
 * 无法查到其他部门/租户的数据，导致唯一性校验、用户存在性校验、部门/岗位校验漏判。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserCommandHandler {

    private final UserDomainService userDomainService;
    private final UserRepository userRepository;
    private final TenantQueryHandler tenantQueryHandler;
    private final DeptQueryHandler deptQueryHandler;
    private final PostQueryHandler postQueryHandler;
    private final io.adana.infinite.system.domain.service.OAuth2TokenDomainService
            oAuth2TokenDomainService;

    // ===== 用户 CRUD =====

    public Long handleCreate(UserCreateCommand command) {
        // 1. 校验租户账号配额（独立于 executeIgnore，使用 TenantManager 自动隔离）
        tenantQueryHandler.validateTenantUserQuota();

        // 2. 关闭数据权限，统一校验（用户唯一性 + 部门/岗位有效性）
        DataPermissionUtils.executeIgnore(
                () -> {
                    // 2.1 用户名/手机号/邮箱唯一性校验（创建场景 id=null）
                    userDomainService.validateUserUnique(
                            null, command.getUsername(), command.getMobile(), command.getEmail());
                    // 2.2 部门存在且启用
                    if (command.getDeptId() != null) {
                        deptQueryHandler.validateDeptList(
                                Collections.singleton(command.getDeptId()));
                    }
                    // 2.3 岗位存在且启用
                    postQueryHandler.validatePostList(command.getPostIds());
                });

        // 3. 创建用户（仅密码加密 + 创建聚合根，不再内联校验）
        User user =
                userDomainService.createUser(
                        command.getUsername(), command.getPassword(), command.getNickName());

        // 4. 设置额外信息
        user.updateBasicInfo(
                command.getNickName(),
                command.getSex(),
                command.getEmail(),
                command.getMobile(),
                command.getRemark(),
                command.getDeptId(),
                command.getPostIds());

        userRepository.save(user);

        log.info(
                "[handleCreate] userId={}, username={}",
                user.getUserId().getValue(),
                command.getUsername());
        return user.getUserId().getValue();
    }

    public Boolean handleUpdate(UserUpdateCommand command) {
        // 1. 关闭数据权限，统一校验（用户存在 + 唯一性 + 部门/岗位有效性）
        User user =
                DataPermissionUtils.executeIgnore(
                        () -> {
                            // 1.1 校验用户存在（更新场景，跨部门可见）
                            User existing =
                                    userRepository.findOrThrow(new UserId(command.getUserId()));
                            // 1.2 手机号/邮箱唯一性校验（排除自身）。
                            //    username 不在 UserUpdateCommand 中（设计上不允许修改），传 null 跳过该项校验
                            userDomainService.validateUserUnique(
                                    command.getUserId(),
                                    null,
                                    command.getMobile(),
                                    command.getEmail());
                            // 1.3 部门存在且启用
                            if (command.getDeptId() != null) {
                                deptQueryHandler.validateDeptList(
                                        Collections.singleton(command.getDeptId()));
                            }
                            // 1.4 岗位存在且启用
                            postQueryHandler.validatePostList(command.getPostIds());
                            return existing;
                        });

        // 2. 更新基本信息 + 持久化
        user.updateBasicInfo(
                command.getNickName(),
                command.getSex(),
                command.getEmail(),
                command.getMobile(),
                command.getRemark(),
                command.getDeptId(),
                command.getPostIds());
        return userRepository.save(user);
    }

    public Boolean handleDelete(UserDeleteCommand command) {
        // 关闭数据权限，确保跨部门删除可见
        if (command.getUserIds() != null && !command.getUserIds().isEmpty()) {
            List<Long> userIds = command.getUserIds();
            return DataPermissionUtils.executeIgnore(() -> userRepository.deleteByIds(userIds));
        } else if (command.getUserId() != null) {
            User user =
                    DataPermissionUtils.executeIgnore(
                            () -> {
                                User u =
                                        userRepository.findOrThrow(new UserId(command.getUserId()));
                                u.delete();
                                return u;
                            });
            return userRepository.delete(user);
        }
        throw new ServerException("传入参数userId/userIds不能为空");
    }

    // ===== 密码管理 =====

    public boolean handlePasswordChange(UserPasswordChangeCommand command) {
        // 关闭数据权限，确保跨部门操作可见
        User user =
                DataPermissionUtils.executeIgnore(
                        () -> {
                            User u = userRepository.findOrThrow(new UserId(command.getUserId()));
                            u.changePassword(
                                    command.getOldPassword(),
                                    command.getNewPassword(),
                                    userDomainService.getPasswordEncryptionService());
                            return u;
                        });
        return userRepository.save(user);
    }

    public boolean handleResetPassword(Long userId, String newPassword) {
        // 关闭数据权限，确保跨部门操作可见
        User user =
                DataPermissionUtils.executeIgnore(
                        () -> {
                            User u = userRepository.findOrThrow(new UserId(userId));
                            u.resetPassword(
                                    newPassword, userDomainService.getPasswordEncryptionService());
                            return u;
                        });
        return userRepository.save(user);
    }

    /**
     * 踢用户下线
     *
     * <p>删除该用户的全部刷新令牌并提升令牌版本号，已签发的访问令牌立即失效。版本号按用户计数，因此是该用户的所有设备一起下线， 无法只踢某一台设备。
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean handleKick(Long userId) {
        // 不允许把自己踢下线：当前请求也会立即失效，退出登录应使用「注销」
        if (Objects.equals(userId, SecurityFrameworkUtil.getLoginUserId())) {
            throw new ServerException("不能将自己踢下线，如需退出请使用注销");
        }
        // 关闭数据权限：校验用户存在、吊销令牌时按用户编号读取用户，不能受操作者的部门数据权限影响。
        // 用户按当前租户查询，只能踢本租户的用户
        DataPermissionUtils.executeIgnore(
                () -> {
                    userRepository.findOrThrow(new UserId(userId));
                    oAuth2TokenDomainService.removeAccessToken(
                            userId, UserTypeEnum.ADMIN.getValue());
                });
        log.info("[handleKick] userId={} 已被踢下线", userId);
        return true;
    }

    // ===== 状态管理 =====

    public boolean handleStatusChange(UserStatusChangeCommand command) {
        // 关闭数据权限，确保跨部门操作可见
        User user =
                DataPermissionUtils.executeIgnore(
                        () -> {
                            User u = userRepository.findOrThrow(new UserId(command.getUserId()));
                            UserStatusEnum newStatus = mapOperationToStatus(command.getOperation());
                            if (newStatus != null) {
                                u.changeStatus(newStatus.getCode());
                            }
                            return u;
                        });
        return userRepository.save(user);
    }

    // ===== 工具方法 =====

    private UserStatusEnum mapOperationToStatus(UserStatusOperationEnum operation) {
        if (operation == null) {
            return null;
        }
        return switch (operation) {
            case ENABLED, UNLOCK -> UserStatusEnum.ENABLED;
            case DISABLED -> UserStatusEnum.DISABLED;
            case LOCKED -> UserStatusEnum.LOCKED;
        };
    }
}
