package io.adana.infinite.system.interfaces;

import io.adana.infinite.system.application.service.UserCommandService;
import io.adana.infinite.system.application.service.UserQueryService;
import io.adana.infinite.system.dto.command.UserCreateCommand;
import io.adana.infinite.system.dto.command.UserPasswordChangeCommand;
import io.adana.infinite.system.dto.command.UserStatusChangeCommand;
import io.adana.infinite.system.dto.command.UserUpdateCommand;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户控制器
 * <p>
 * 提供用户管理的RESTful API接口
 * </p>
 */
@Slf4j
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "用户管理", description = "用户相关接口")
public class UserController {

    private final UserCommandService userCommandService;
    private final UserQueryService userQueryService;

    // ==================== 用户 CRUD ====================

    /**
     * 创建用户
     */
    @PostMapping
    @Operation(summary = "创建用户")
    @PreAuthorize("@ss.hasPermission('system::user:create')")
    public UserResponse createUser(@Valid @RequestBody UserCreateCommand command) {
        log.info("REST request to create user: {}", command.getUsername());
        return userCommandService.createUser(command);
    }

    /**
     * 更新用户
     */
    @PutMapping("/{userId}")
    @Operation(summary = "更新用户")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public UserResponse updateUser(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Valid @RequestBody UserUpdateCommand command) {
        log.info("REST request to update user: {}", userId);
        command.setUserId(userId);
        return userCommandService.updateUser(command);
    }

    /**
     * 删除用户
     */
    @DeleteMapping("/{userId}")
    @Operation(summary = "删除用户")
    @PreAuthorize("@ss.hasPermission('system::user:delete')")
    public void deleteUser(
            @Parameter(description = "用户ID") @PathVariable Long userId) {
        log.info("REST request to delete user: {}", userId);
        userCommandService.deleteUser(userId, null, null);
    }

    /**
     * 批量删除用户
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除用户")
    @PreAuthorize("@ss.hasPermission('system::user:delete')")
    public void deleteUsers(@RequestBody List<Long> userIds) {
        log.info("REST request to batch delete users: {}", userIds.size());
        userCommandService.deleteUsers(userIds, null, null);
    }

    // ==================== 用户查询 ====================

    /**
     * 分页查询用户
     */
    @PostMapping("/page")
    @Operation(summary = "分页查询用户")
    @PreAuthorize("@ss.hasPermission('system::user:query')")
    public UserPageResponse queryUserPage(@RequestBody UserPageQuery query) {
        log.info("REST request to query user page");
        return userQueryService.queryUserPage(query);
    }

    /**
     * 查询用户详情
     */
    @GetMapping("/{userId}")
    @Operation(summary = "查询用户详情")
    @PreAuthorize("@ss.hasPermission('system::user:query')")
    public UserDetailResponse queryUserDetail(
            @Parameter(description = "用户ID") @PathVariable Long userId) {
        log.info("REST request to query user detail: {}", userId);
        return userQueryService.queryUserDetail(userId);
    }

    /**
     * 获取简单用户列表（用于下拉选项）
     */
    @GetMapping("/simple")
    @Operation(summary = "获取简单用户列表", description = "只包含启用状态的用户，主要用于前端的下拉选项")
    public List<UserSimpleResponse> getSimpleUserList(UserSimpleQuery query) {
        log.info("REST request to get simple user list");
        return userQueryService.querySimpleUserList(query);
    }

    /**
     * 获取所有启用的用户（用于下拉选项）
     */
    @GetMapping("/enabled")
    @Operation(summary = "获取所有启用的用户")
    public List<UserSimpleResponse> getAllEnabledUsers() {
        log.info("REST request to get all enabled users");
        return userQueryService.queryAllEnabledUsers();
    }

    // ==================== 密码管理 ====================

    /**
     * 修改密码
     */
    @PutMapping("/{userId}/password")
    @Operation(summary = "修改密码")
    public void changePassword(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Valid @RequestBody UserPasswordChangeCommand command) {
        log.info("REST request to change password for user: {}", userId);
        command.setUserId(userId);
        userCommandService.changePassword(command);
    }

    /**
     * 重置密码
     */
    @PutMapping("/{userId}/password/reset")
    @Operation(summary = "重置密码")
    @PreAuthorize("@ss.hasPermission('system::user:update-pwd')")
    public void resetPassword(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Parameter(description = "新密码") @RequestParam String newPassword) {
        log.info("REST request to reset password for user: {}", userId);
        userCommandService.resetPassword(userId, newPassword, null);
    }

    // ==================== 用户状态管理 ====================

    /**
     * 变更用户状态
     */
    @PutMapping("/{userId}/status")
    @Operation(summary = "变更用户状态")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public void changeStatus(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Valid @RequestBody UserStatusChangeCommand command) {
        log.info("REST request to change status for user: {}", userId);
        command.setUserId(userId);
        userCommandService.changeStatus(command);
    }

    /**
     * 启用用户
     */
    @PutMapping("/{userId}/enable")
    @Operation(summary = "启用用户")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public void enableUser(
            @Parameter(description = "用户ID") @PathVariable Long userId) {
        log.info("REST request to enable user: {}", userId);
        UserStatusChangeCommand command = new UserStatusChangeCommand();
        command.setUserId(userId);
        command.setStatus(1);
        userCommandService.changeStatus(command);
    }

    /**
     * 禁用用户
     */
    @PutMapping("/{userId}/disable")
    @Operation(summary = "禁用用户")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public void disableUser(
            @Parameter(description = "用户ID") @PathVariable Long userId) {
        log.info("REST request to disable user: {}", userId);
        UserStatusChangeCommand command = new UserStatusChangeCommand();
        command.setUserId(userId);
        command.setStatus(0);
        userCommandService.changeStatus(command);
    }

    /**
     * 锁定用户
     */
    @PutMapping("/{userId}/lock")
    @Operation(summary = "锁定用户")
    @PreAuthorize("@ss.hasPermission('system::user:update')")
    public void lockUser(
            @Parameter(description = "用户ID") @PathVariable Long userId) {
        log.info("REST request to lock user: {}", userId);
        UserStatusChangeCommand command = new UserStatusChangeCommand();
        command.setUserId(userId);
        command.setStatus(2);
        userCommandService.changeStatus(command);
    }

    // ==================== 角色管理 ====================

    /**
     * 分配角色
     */
    @PutMapping("/{userId}/roles")
    @Operation(summary = "分配角色")
    public void assignRole(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @RequestBody List<Long> roleIds) {
        log.info("REST request to assign roles to user: {}", userId);
        userCommandService.assignRole(userId, roleIds, null);
    }


}
