package io.adana.infinite.system.interfaces;

import io.adana.infinite.system.application.command.UserCreateCommand;
import io.adana.infinite.system.application.command.UserDeleteCommand;
import io.adana.infinite.system.application.command.UserPasswordChangeCommand;
import io.adana.infinite.system.application.command.UserStatusChangeCommand;
import io.adana.infinite.system.application.command.UserUpdateCommand;
import io.adana.infinite.system.application.command.user.UserCommandHandler;
import io.adana.infinite.system.application.command.user.UserPasswordChangeCommandHandler;
import io.adana.infinite.system.application.command.user.UserStatusChangeCommandHandler;
import io.adana.infinite.system.application.query.UserDetailQueryHandler;
import io.adana.infinite.system.application.query.UserPageQueryHandler;
import io.adana.infinite.system.application.query.UserSimpleQueryHandler;
import io.adana.infinite.system.dto.enums.UserStatusOperationEnum;
import io.adana.infinite.system.dto.query.UserPageQuery;
import io.adana.infinite.system.dto.query.UserSimpleQuery;
import io.adana.infinite.system.dto.response.UserDetailResponse;
import io.adana.infinite.system.dto.response.UserPageResponse;
import io.adana.infinite.system.dto.response.UserResponse;
import io.adana.infinite.system.dto.response.UserSimpleResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 用户控制器
 *
 * <p>提供用户管理的RESTful API接口
 *
 * <p>直接注入命令/查询处理器，消除应用服务门面层的冗余转发
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/system/users")
@RequiredArgsConstructor
@Tag(name = "用户管理", description = "用户相关接口")
public class UserController {

    private final UserCommandHandler userCommandHandler;
    private final UserPasswordChangeCommandHandler passwordChangeCommandHandler;
    private final UserStatusChangeCommandHandler statusChangeCommandHandler;
    private final UserPageQueryHandler userPageQueryHandler;
    private final UserDetailQueryHandler userDetailQueryHandler;
    private final UserSimpleQueryHandler userSimpleQueryHandler;

    // ==================== 用户 CRUD ====================

    /** 创建用户 */
    @PostMapping
    @Operation(summary = "创建用户")
    @PreAuthorize("@ss.hasPermission('system::user:create')")
    public UserResponse createUser(@Valid @RequestBody UserCreateCommand command) {
        return userCommandHandler.handleCreate(command);
    }

    /** 更新用户 */
    @PutMapping("/{userId}")
    @Operation(summary = "更新用户")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public UserResponse updateUser(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Valid @RequestBody UserUpdateCommand command) {
        command.setUserId(userId);
        return userCommandHandler.handleUpdate(command);
    }

    /** 删除用户 */
    @DeleteMapping("/{userId}")
    @Operation(summary = "删除用户")
    @PreAuthorize("@ss.hasPermission('system::user:delete')")
    public void deleteUser(@Parameter(description = "用户ID") @PathVariable Long userId) {
        UserDeleteCommand command = new UserDeleteCommand(userId, null, null);
        userCommandHandler.handleDelete(command);
    }

    /** 批量删除用户 */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除用户")
    @PreAuthorize("@ss.hasPermission('system::user:delete')")
    public void deleteUsers(@RequestBody List<Long> userIds) {
        UserDeleteCommand command = new UserDeleteCommand();
        command.setUserIds(userIds);
        userCommandHandler.handleDelete(command);
    }

    // ==================== 用户查询 ====================

    /** 分页查询用户 */
    @PostMapping("/page")
    @Operation(summary = "分页查询用户")
    @PreAuthorize("@ss.hasPermission('system::user:query')")
    public UserPageResponse queryUserPage(@RequestBody UserPageQuery query) {
        return userPageQueryHandler.handle(query);
    }

    /** 查询用户详情 */
    @GetMapping("/{userId}")
    @Operation(summary = "查询用户详情")
    @PreAuthorize("@ss.hasPermission('system::user:query')")
    public UserDetailResponse queryUserDetail(
            @Parameter(description = "用户ID") @PathVariable Long userId) {
        return userDetailQueryHandler.handle(userId);
    }

    /** 获取简单用户列表（用于下拉选项） */
    @GetMapping("/simple")
    @Operation(summary = "获取简单用户列表", description = "只包含启用状态的用户，主要用于前端的下拉选项")
    public List<UserSimpleResponse> getSimpleUserList(UserSimpleQuery query) {
        return userSimpleQueryHandler.handle(query);
    }

    /** 获取所有启用的用户（用于下拉选项） */
    @GetMapping("/enabled")
    @Operation(summary = "获取所有启用的用户")
    public List<UserSimpleResponse> getAllEnabledUsers() {
        return userSimpleQueryHandler.getAllEnabledUsers();
    }

    // ==================== 密码管理 ====================

    /** 修改密码 */
    @PutMapping("/{userId}/password")
    @Operation(summary = "修改密码")
    public void changePassword(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Valid @RequestBody UserPasswordChangeCommand command) {
        command.setUserId(userId);
        passwordChangeCommandHandler.handle(command);
    }

    /** 重置密码 */
    @PutMapping("/{userId}/password/reset")
    @Operation(summary = "重置密码")
    @PreAuthorize("@ss.hasPermission('system::user:update-pwd')")
    public void resetPassword(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Parameter(description = "新密码") @RequestParam String newPassword) {
        passwordChangeCommandHandler.resetPassword(userId, newPassword, null);
    }

    // ==================== 用户状态管理 ====================

    /** 变更用户状态（通用接口） */
    @PutMapping("/{userId}/status")
    @Operation(summary = "变更用户状态")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public void changeStatus(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Valid @RequestBody UserStatusChangeCommand command) {
        command.setUserId(userId);
        statusChangeCommandHandler.handle(command);
    }

    /** 启用用户 */
    @PutMapping("/{userId}/enable")
    @Operation(summary = "启用用户")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public void enableUser(@Parameter(description = "用户ID") @PathVariable Long userId) {
        statusChangeCommandHandler.handle(
                UserStatusChangeCommand.of(userId, UserStatusOperationEnum.ENABLED));
    }

    /** 禁用用户 */
    @PutMapping("/{userId}/disable")
    @Operation(summary = "禁用用户")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public void disableUser(@Parameter(description = "用户ID") @PathVariable Long userId) {
        statusChangeCommandHandler.handle(
                UserStatusChangeCommand.of(userId, UserStatusOperationEnum.DISABLED));
    }

    /** 锁定用户 */
    @PutMapping("/{userId}/lock")
    @Operation(summary = "锁定用户")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public void lockUser(@Parameter(description = "用户ID") @PathVariable Long userId) {
        statusChangeCommandHandler.handle(
                UserStatusChangeCommand.of(userId, UserStatusOperationEnum.LOCKED));
    }

    /** 解锁用户 */
    @PutMapping("/{userId}/unlock")
    @Operation(summary = "解锁用户")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public void unlockUser(@Parameter(description = "用户ID") @PathVariable Long userId) {
        statusChangeCommandHandler.handle(
                UserStatusChangeCommand.of(userId, UserStatusOperationEnum.UNLOCK));
    }
}
