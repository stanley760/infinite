package io.adana.infinite.system.interfaces.admin.user;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.system.application.command.user.*;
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
 * <p>直接注入命令/查询处理器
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

    @PostMapping
    @Operation(summary = "创建用户")
    @PreAuthorize("@ss.hasPermission('system::user:create')")
    public BaseResponse<Long> createUser(@Valid @RequestBody UserCreateCommand command) {
        return BaseResponse.success(userCommandHandler.handleCreate(command));
    }

    @PutMapping("/{userId}")
    @Operation(summary = "更新用户")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public BaseResponse<Boolean> updateUser(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Valid @RequestBody UserUpdateCommand command) {
        command.setUserId(userId);
        return BaseResponse.of(userCommandHandler.handleUpdate(command), "更新用户失败");
    }

    @DeleteMapping("/{userId}")
    @Operation(summary = "删除用户")
    @PreAuthorize("@ss.hasPermission('system::user:delete')")
    public BaseResponse<Boolean> deleteUser(
            @Parameter(description = "用户ID") @PathVariable Long userId) {
        UserDeleteCommand command = new UserDeleteCommand(userId);
        return BaseResponse.of(
                userCommandHandler.handleDelete(command), "删除用户id:" + userId + " 操作失败");
    }

    @DeleteMapping("/batch")
    @Operation(summary = "批量删除用户")
    @PreAuthorize("@ss.hasPermission('system::user:delete')")
    public BaseResponse<Boolean> deleteUsers(@RequestBody List<Long> userIds) {
        UserDeleteCommand command = new UserDeleteCommand();
        command.setUserIds(userIds);
        return BaseResponse.of(userCommandHandler.handleDelete(command), "批量删除用户失败");
    }

    // ==================== 密码管理 ====================

    @PutMapping("/{userId}/password")
    @Operation(summary = "修改密码")
    public BaseResponse<Boolean> changePassword(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Valid @RequestBody UserPasswordChangeCommand command) {
        command.setUserId(userId);
        return BaseResponse.of(
                userCommandHandler.handlePasswordChange(command), "用户id:" + userId + "修改密码, 操作失败");
    }

    @PutMapping("/{userId}/password/reset")
    @Operation(summary = "重置密码")
    @PreAuthorize("@ss.hasPermission('system::user:update-pwd')")
    public BaseResponse<Boolean> resetPassword(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Parameter(description = "新密码") @RequestParam String newPassword) {
        return BaseResponse.of(
                userCommandHandler.handleResetPassword(userId, newPassword),
                "用户id:" + userId + "重置密码, 操作失败");
    }

    @PutMapping("/{userId}/kick")
    @Operation(summary = "踢用户下线（该用户所有设备的登录态立即失效）")
    @PreAuthorize("@ss.hasPermission('system::user:kick')")
    public BaseResponse<Boolean> kickUser(
            @Parameter(description = "用户ID") @PathVariable Long userId) {
        return BaseResponse.of(
                userCommandHandler.handleKick(userId), "用户id:" + userId + "踢下线, 操作失败");
    }

    // ==================== 用户状态管理 ====================

    @PutMapping("/{userId}/status")
    @Operation(summary = "变更用户状态")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public BaseResponse<Boolean> changeStatus(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Valid @RequestBody UserStatusChangeCommand command) {
        command.setUserId(userId);
        return BaseResponse.of(
                userCommandHandler.handleStatusChange(command), "变更用户id:" + userId + "状态, 操作失败");
    }
}
