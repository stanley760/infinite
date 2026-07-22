package io.adana.infinite.system.interfaces;

import io.adana.infinite.framework.common.controller.InfiniteCommonController;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.system.application.command.user.*;
import io.adana.infinite.system.application.query.UserQueryHandler;
import io.adana.infinite.system.dto.enums.UserStatusOperationEnum;
import io.adana.infinite.system.dto.query.UserPageQuery;
import io.adana.infinite.system.dto.response.UserPageResponse;
import io.adana.infinite.system.dto.response.UserResponse;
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
 * <p>直接注入命令/查询处理器，消除应用服务门面层的冗余转发
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/system/users")
@RequiredArgsConstructor
@Tag(name = "用户管理", description = "用户相关接口")
public class UserController extends InfiniteCommonController<UserResponse> {

    private final UserCommandHandler userCommandHandler;
    private final UserQueryHandler userQueryHandler;

    // ==================== 用户 CRUD ====================

    @PostMapping
    @Operation(summary = "创建用户")
    @PreAuthorize("@ss.hasPermission('system::user:create')")
    public BaseResponse<UserResponse> createUser(@Valid @RequestBody UserCreateCommand command) {
        return success(userCommandHandler.handleCreate(command));
    }

    @PutMapping("/{userId}")
    @Operation(summary = "更新用户")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public BaseResponse<UserResponse> updateUser(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Valid @RequestBody UserUpdateCommand command) {
        command.setUserId(userId);
        return success(userCommandHandler.handleUpdate(command));
    }

    @DeleteMapping("/{userId}")
    @Operation(summary = "删除用户")
    @PreAuthorize("@ss.hasPermission('system::user:delete')")
    public void deleteUser(@Parameter(description = "用户ID") @PathVariable Long userId) {
        UserDeleteCommand command = new UserDeleteCommand(userId, null, null);
        userCommandHandler.handleDelete(command);
    }

    @DeleteMapping("/batch")
    @Operation(summary = "批量删除用户")
    @PreAuthorize("@ss.hasPermission('system::user:delete')")
    public void deleteUsers(@RequestBody List<Long> userIds) {
        UserDeleteCommand command = new UserDeleteCommand();
        command.setUserIds(userIds);
        userCommandHandler.handleDelete(command);
    }

    // ==================== 用户查询 ====================

    @PostMapping("/page")
    @Operation(summary = "分页查询用户")
    @PreAuthorize("@ss.hasPermission('system::user:query')")
    public UserPageResponse queryUserPage(@RequestBody UserPageQuery query) {
        return userQueryHandler.findPage(query);
    }

    @GetMapping("/{userId}")
    @Operation(summary = "查询用户详情")
    @PreAuthorize("@ss.hasPermission('system::user:query')")
    public UserResponse queryUserDetail(
            @Parameter(description = "用户ID") @PathVariable Long userId) {
        return userQueryHandler.findById(userId);
    }

    // ==================== 密码管理 ====================

    @PutMapping("/{userId}/password")
    @Operation(summary = "修改密码")
    public void changePassword(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Valid @RequestBody UserPasswordChangeCommand command) {
        command.setUserId(userId);
        userCommandHandler.handlePasswordChange(command);
    }

    @PutMapping("/{userId}/password/reset")
    @Operation(summary = "重置密码")
    @PreAuthorize("@ss.hasPermission('system::user:update-pwd')")
    public void resetPassword(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Parameter(description = "新密码") @RequestParam String newPassword) {
        userCommandHandler.handleResetPassword(userId, newPassword);
    }

    // ==================== 用户状态管理 ====================

    @PutMapping("/{userId}/status")
    @Operation(summary = "变更用户状态")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public void changeStatus(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Valid @RequestBody UserStatusChangeCommand command) {
        command.setUserId(userId);
        userCommandHandler.handleStatusChange(command);
    }

    @PutMapping("/{userId}/enable")
    @Operation(summary = "启用用户")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public void enableUser(@Parameter(description = "用户ID") @PathVariable Long userId) {
        UserStatusChangeCommand command =
                UserStatusChangeCommand.of(userId, UserStatusOperationEnum.ENABLED);
        userCommandHandler.handleStatusChange(command);
    }

    @PutMapping("/{userId}/disable")
    @Operation(summary = "禁用用户")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public void disableUser(@Parameter(description = "用户ID") @PathVariable Long userId) {
        UserStatusChangeCommand command =
                UserStatusChangeCommand.of(userId, UserStatusOperationEnum.DISABLED);
        userCommandHandler.handleStatusChange(command);
    }

    @PutMapping("/{userId}/lock")
    @Operation(summary = "锁定用户")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public void lockUser(@Parameter(description = "用户ID") @PathVariable Long userId) {
        UserStatusChangeCommand command =
                UserStatusChangeCommand.of(userId, UserStatusOperationEnum.LOCKED);
        userCommandHandler.handleStatusChange(command);
    }

    @PutMapping("/{userId}/unlock")
    @Operation(summary = "解锁用户")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public void unlockUser(@Parameter(description = "用户ID") @PathVariable Long userId) {
        UserStatusChangeCommand command =
                UserStatusChangeCommand.of(userId, UserStatusOperationEnum.UNLOCK);
        userCommandHandler.handleStatusChange(command);
    }
}
