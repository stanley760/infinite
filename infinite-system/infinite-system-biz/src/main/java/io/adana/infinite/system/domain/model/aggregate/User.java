package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.system.domain.event.*;
import io.adana.infinite.system.domain.exception.UserDomainException;
import io.adana.infinite.system.domain.model.entity.UserDepartment;
import io.adana.infinite.system.domain.model.entity.UserRole;
import io.adana.infinite.system.domain.model.valueobject.*;
import io.adana.infinite.system.domain.service.PasswordEncryptionService;
import io.adana.infinite.system.dto.enums.GenderEnum;
import io.adana.infinite.system.dto.enums.UserStatusEnum;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 用户聚合根
 * <p>
 * 用户聚合的核心实体，负责：
 * 1. 维护用户的核心状态和行为
 * 2. 管理聚合内部实体（角色、部门）
 * 3. 发布领域事件
 * 4. 保证聚合内数据一致性
 * </p>
 */
@Getter
public class User {

    // ===== 聚合根标识 =====
    private final UserId userId;

    // ===== 基本属性 =====
    private final String userNo;
    private final Username username;
    private Password password;
    private String nickName;
    @Setter
    private GenderEnum gender;
    @Setter
    private Avatar avatar;
    @Setter
    private Email email;
    @Setter
    private Phone phone;
    @Setter
    private String detailAddress;
    @Setter
    private UserStatusEnum status;

    // ===== 登录相关信息 =====
    @Setter
    private LocalDateTime lastLoginTime;
    @Setter
    private String lastLoginIp;

    // ===== 审计字段 =====
    @Setter
    private LocalDateTime createTime;
    private Long creatorId;
    private String creatorName;
    @Setter
    private LocalDateTime updateTime;
    @Setter
    private Long updaterId;
    @Setter
    private String updaterName;
    @Setter
    private Integer delFlag;

    // ===== 聚合内实体集合 =====
    private Set<UserRole> roles;
    private Set<UserDepartment> departments;

    // ===== 领域事件（临时存储，发布后清空） =====
    private transient List<Object> domainEvents;

    // ===== 私有构造函数 =====
    private User(UserId userId, String userNo, Username username, Password password,
                 String nickName, UserStatusEnum status) {
        this.userId = userId;
        this.userNo = userNo;
        this.username = username;
        this.password = password;
        this.nickName = nickName;
        this.status = status;
        this.gender = GenderEnum.UNKNOWN;
        this.avatar = new Avatar(null);
        this.email = new Email(null);
        this.phone = new Phone(null);
        this.roles = new HashSet<>();
        this.departments = new HashSet<>();
        this.createTime = LocalDateTime.now();
        this.delFlag = 0;
        this.domainEvents = new ArrayList<>();
    }

    // ===== 工厂方法 =====

    /**
     * 创建新用户
     *
     * @param userId      用户ID
     * @param userNo      用户编号
     * @param username    用户名
     * @param password    密码
     * @param nickName    昵称
     * @param creatorId   创建者ID
     * @param creatorName 创建者名称
     * @return 用户聚合根
     */
    public static User create(UserId userId, String userNo, Username username,
                              Password password, String nickName, Long creatorId,
                              String creatorName) {
        User user = new User(userId, userNo, username, password, nickName, UserStatusEnum.ENABLED);
        user.creatorId = creatorId;
        user.creatorName = creatorName;
        user.updaterId = creatorId;
        user.updaterName = creatorName;

        // 发布用户创建事件
        user.addDomainEvent(new UserCreatedEvent(
                userId.getValue(),
                username.getValue(),
                userNo,
                LocalDateTime.now()
        ));

        return user;
    }

    // ===== 业务行为方法 =====

    /**
     * 修改密码
     *
     * @param oldPassword       旧密码
     * @param newPassword       新密码
     * @param encryptionService 密码加密服务
     */
    public void changePassword(String oldPassword, String newPassword,
                               PasswordEncryptionService encryptionService) {

        Asserts.isTrue(password.matches(oldPassword, encryptionService))
                .throwException(UserDomainException.USER_OLD_PASSWORD_ERROR);

        this.password = this.password.changePassword(newPassword, encryptionService);
        this.updateTime = LocalDateTime.now();

        // 发布密码变更事件
        addDomainEvent(new PasswordChangedEvent(
                this.userId.getValue(),
                this.username.getValue(),
                LocalDateTime.now()
        ));
    }

    /**
     * 重置密码（管理员操作）
     *
     * @param newPassword       新密码
     * @param encryptionService 密码加密服务
     */
    public void resetPassword(String newPassword, PasswordEncryptionService encryptionService) {
        this.password = new Password(newPassword, encryptionService);
        this.updateTime = LocalDateTime.now();

        // 发布密码重置事件
        addDomainEvent(new PasswordChangedEvent(
                this.userId.getValue(),
                this.username.getValue(),
                LocalDateTime.now()
        ));
    }

    /**
     * 修改状态
     *
     * @param newStatus 新状态
     */
    public void changeStatus(UserStatusEnum newStatus) {
        if (this.status == newStatus) {
            return;
        }

        UserStatusEnum oldStatus = this.status;
        this.status = newStatus;
        this.updateTime = LocalDateTime.now();

        // 发布状态变更事件
        addDomainEvent(new UserStatusChangedEvent(
                this.userId.getValue(),
                this.username.getValue(),
                oldStatus,
                newStatus,
                LocalDateTime.now()
        ));
    }

    /**
     * 锁定用户
     */
    public void lock() {
        if (this.status == UserStatusEnum.LOCKED) {
            return;
        }
        changeStatus(UserStatusEnum.LOCKED);
    }

    /**
     * 解锁用户
     */
    public void unlock() {

        Asserts.isFalse(this.status != UserStatusEnum.LOCKED)
                .throwException(UserDomainException.USER_OPERATE_STATUS_ERROR);

        changeStatus(UserStatusEnum.ENABLED);
    }

    /**
     * 禁用用户
     */
    public void disable() {
        if (this.status == UserStatusEnum.DISABLED) {
            return;
        }
        changeStatus(UserStatusEnum.DISABLED);
    }

    /**
     * 启用用户
     */
    public void enable() {
        if (this.status == UserStatusEnum.ENABLED) {
            return;
        }
        changeStatus(UserStatusEnum.ENABLED);
    }

    /**
     * 更新基本信息
     *
     * @param nickName      昵称
     * @param gender        性别
     * @param email         邮箱
     * @param phone         手机号
     * @param detailAddress 详细地址
     * @param updaterId     更新者ID
     */
    public void updateBasicInfo(String nickName, GenderEnum gender, Email email,
                                Phone phone, String detailAddress, Long updaterId) {
        if (nickName != null) {
            this.nickName = nickName;
        }
        if (gender != null) {
            this.gender = gender;
        }
        if (email != null) {
            this.email = email;
        }
        if (phone != null) {
            this.phone = phone;
        }
        if (detailAddress != null) {
            this.detailAddress = detailAddress;
        }
        this.updaterId = updaterId;
        this.updateTime = LocalDateTime.now();

        // 发布用户更新事件
        addDomainEvent(new UserUpdatedEvent(
                this.userId.getValue(),
                this.username.getValue(),
                LocalDateTime.now()
        ));
    }

    /**
     * 更新头像
     *
     * @param avatarUrl 头像URL
     */
    public void updateAvatar(String avatarUrl) {
        this.avatar = new Avatar(avatarUrl);
        this.updateTime = LocalDateTime.now();

        // 发布用户更新事件
        addDomainEvent(new UserUpdatedEvent(
                this.userId.getValue(),
                this.username.getValue(),
                LocalDateTime.now()
        ));
    }

    /**
     * 记录登录信息
     *
     * @param loginIp 登录IP
     */
    public void recordLogin(String loginIp) {
        this.lastLoginTime = LocalDateTime.now();
        this.lastLoginIp = loginIp;
        this.updateTime = LocalDateTime.now();

        // 发布用户登录事件
        addDomainEvent(new UserLoggedInEvent(
                this.userId.getValue(),
                this.username.getValue(),
                loginIp,
                LocalDateTime.now()
        ));
    }

    /**
     * 分配角色
     *
     * @param roleId 角色ID
     */
    public void assignRole(Long roleId) {
        assignRole(roleId, null);
    }

    /**
     * 分配角色（含操作者信息）
     *
     * @param roleId     角色ID
     * @param operatorId 操作者ID（执行角色分配的管理员），可为 null
     */
    public void assignRole(Long roleId, Long operatorId) {
        if (roleId == null) {
            throw new IllegalArgumentException("RoleId cannot be null");
        }

        UserRole userRole = new UserRole(this.userId.getValue(), roleId);
        if (this.roles.add(userRole)) {
            this.updateTime = LocalDateTime.now();

            // 发布角色分配事件（含操作者信息，用于审计日志）
            addDomainEvent(new UserRoleAssignedEvent(
                    this.userId.getValue(),
                    this.username.getValue(),
                    roleId,
                    LocalDateTime.now()
            ));
        }
    }

    /**
     * 批量分配角色
     *
     * @param roleIds 角色ID列表
     */
    public void assignRoles(List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }

        assignRoles(roleIds, null);
    }

    /**
     * 批量分配角色（含操作者信息）
     *
     * @param roleIds    角色ID列表
     * @param operatorId 操作者ID（执行角色分配的管理员），可为 null
     */
    public void assignRoles(List<Long> roleIds, Long operatorId) {
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }

        for (Long roleId : roleIds) {
            assignRole(roleId, operatorId);
        }
    }

    /**
     * 移除角色
     *
     * @param roleId 角色ID
     */
    public void removeRole(Long roleId) {
        if (roleId == null) {
            return;
        }

        this.roles.removeIf(userRole -> userRole.getRoleId().equals(roleId));
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 清空所有角色
     */
    public void clearRoles() {
        this.roles.clear();
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 设置部门
     *
     * @param deptId    部门ID
     * @param isPrimary 是否为主部门
     */
    public void setDepartment(Long deptId, Boolean isPrimary) {
        if (deptId == null) {
            throw new IllegalArgumentException("DeptId cannot be null");
        }

        // 清除之前的部门关联
        this.departments.clear();

        UserDepartment userDepartment = new UserDepartment(
                this.userId.getValue(),
                deptId,
                isPrimary
        );
        this.departments.add(userDepartment);
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 删除用户（逻辑删除）
     *
     * @param deletorId   删除者ID
     * @param deletorName 删除者名称
     */
    public void delete(Long deletorId, String deletorName) {
        this.delFlag = 1;
        this.updaterId = deletorId;
        this.updaterName = deletorName;
        this.updateTime = LocalDateTime.now();

        // 发布用户删除事件
        addDomainEvent(new UserDeletedEvent(
                this.userId.getValue(),
                this.username.getValue(),
                deletorId,
                LocalDateTime.now()
        ));
    }

    /**
     * 恢复已删除的用户
     *
     * @param restorerId   恢复者ID
     * @param restorerName 恢复者名称
     */
    public void restore(Long restorerId, String restorerName) {
        this.delFlag = 0;
        this.updaterId = restorerId;
        this.updaterName = restorerName;
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 检查用户是否可以登录
     *
     * @return 是否可以登录
     */
    public boolean canLogin() {
        return this.delFlag == 0 && this.status.canLogin();
    }

    /**
     * 检查用户是否已删除
     *
     * @return 是否已删除
     */
    public boolean isDeleted() {
        return this.delFlag == 1;
    }

    /**
     * 获取角色ID列表
     *
     * @return 角色ID列表
     */
    public List<Long> getRoleIds() {
        return this.roles.stream()
                .map(UserRole::getRoleId)
                .collect(Collectors.toList());
    }

    /**
     * 获取主部门ID
     *
     * @return 主部门ID，如果没有则返回null
     */
    public Long getPrimaryDeptId() {
        return this.departments.stream()
                .filter(UserDepartment::getIsPrimary)
                .findFirst()
                .map(UserDepartment::getDeptId)
                .orElse(null);
    }

    // ===== 领域事件管理 =====

    private void addDomainEvent(Object event) {
        if (this.domainEvents == null) {
            this.domainEvents = new ArrayList<>();
        }
        this.domainEvents.add(event);
    }

    public List<Object> getDomainEvents() {
        return this.domainEvents != null ?
                new ArrayList<>(this.domainEvents) : Collections.emptyList();
    }

    public void clearDomainEvents() {
        if (this.domainEvents != null) {
            this.domainEvents.clear();
        }
    }

    // ===== 用于从数据库恢复对象的设置方法 =====

    public void setRoles(Set<UserRole> roles) {
        this.roles = roles != null ? roles : new HashSet<>();
    }

    public void setDepartments(Set<UserDepartment> departments) {
        this.departments = departments != null ? departments : new HashSet<>();
    }
}
