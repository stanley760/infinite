package io.adana.infinite.system.interfaces;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.system.application.command.user.*;
import io.adana.infinite.system.application.query.UserQueryHandler;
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
public class UserController {

    private final UserCommandHandler userCommandHandler;
    private final UserQueryHandler userQueryHandler;

    // ==================== 用户 CRUD ====================

    @PostMapping
    @Operation(summary = "创建用户")
    @PreAuthorize("@ss.hasPermission('system::user:create')")
    public BaseResponse<Boolean> createUser(@Valid @RequestBody UserCreateCommand command) {
        return BaseResponse.success(userCommandHandler.handleCreate(command));
    }

    @PutMapping("/{userId}")
    @Operation(summary = "更新用户")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public BaseResponse<Boolean> updateUser(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Valid @RequestBody UserUpdateCommand command) {
        command.setUserId(userId);
        return BaseResponse.success(userCommandHandler.handleUpdate(command));
    }

    @DeleteMapping("/{userId}")
    @Operation(summary = "删除用户")
    @PreAuthorize("@ss.hasPermission('system::user:delete')")
    public BaseResponse<Void> deleteUser(
            @Parameter(description = "用户ID") @PathVariable Long userId) {
        UserDeleteCommand command = new UserDeleteCommand(userId, null, null);
        userCommandHandler.handleDelete(command);
        return BaseResponse.success();
    }

    @DeleteMapping("/batch")
    @Operation(summary = "批量删除用户")
    @PreAuthorize("@ss.hasPermission('system::user:delete')")
    public BaseResponse<Void> deleteUsers(@RequestBody List<Long> userIds) {
        UserDeleteCommand command = new UserDeleteCommand();
        command.setUserIds(userIds);
        userCommandHandler.handleDelete(command);
        return BaseResponse.success();
    }

    // ==================== 用户查询 ====================

    @PostMapping("/page")
    @Operation(summary = "分页查询用户")
    @PreAuthorize("@ss.hasPermission('system::user:query')")
    public BaseResponse<UserPageResponse> queryUserPage(@RequestBody UserPageQuery query) {
        return BaseResponse.success(userQueryHandler.findPage(query));
    }

    @GetMapping("/{userId}")
    @Operation(summary = "查询用户详情")
    @PreAuthorize("@ss.hasPermission('system::user:query')")
    public BaseResponse<UserResponse> queryUserDetail(
            @Parameter(description = "用户ID") @PathVariable Long userId) {
        return BaseResponse.success(userQueryHandler.findById(userId));
    }

    // ==================== 密码管理 ====================

    @PutMapping("/{userId}/password")
    @Operation(summary = "修改密码")
    public BaseResponse<Void> changePassword(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Valid @RequestBody UserPasswordChangeCommand command) {
        command.setUserId(userId);
        userCommandHandler.handlePasswordChange(command);
        return BaseResponse.success();
    }

    @PutMapping("/{userId}/password/reset")
    @Operation(summary = "重置密码")
    @PreAuthorize("@ss.hasPermission('system::user:update-pwd')")
    public BaseResponse<Void> resetPassword(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Parameter(description = "新密码") @RequestParam String newPassword) {
        userCommandHandler.handleResetPassword(userId, newPassword);
        return BaseResponse.success();
    }

    // ==================== 用户状态管理 ====================

    @PutMapping("/{userId}/status")
    @Operation(summary = "变更用户状态")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public BaseResponse<Void> changeStatus(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Valid @RequestBody UserStatusChangeCommand command) {
        command.setUserId(userId);
        userCommandHandler.handleStatusChange(command);
        return BaseResponse.success();
    }
}
