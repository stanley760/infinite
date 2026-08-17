package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.web.domain.aggregate.StatusAggregateRoot;
import io.adana.infinite.system.domain.event.PasswordChangedEvent;
import io.adana.infinite.system.domain.event.UserCreatedEvent;
import io.adana.infinite.system.domain.exception.UserDomainException;
import io.adana.infinite.system.domain.model.valueobject.Password;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.service.PasswordEncryptionService;
import io.adana.infinite.system.dto.enums.GenderEnum;
import io.adana.infinite.system.dto.enums.UserStatusEnum;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;
import lombok.Getter;

/**
 * 用户聚合根
 *
 * <p>用户聚合的核心实体，负责维护用户的核心状态和行为。 角色分配通过 {@code t_user_role} 关联表在应用层管理，不属于聚合内部。
 *
 * @author stanley
 */
@Getter
public class User extends StatusAggregateRoot {

    // ===== 基本属性 =====
    private final String username;
    // ===== 标识 =====
    private UserId userId;
    private Password password;
    private String nickname;
    private String remark;
    private Long deptId;
    private Set<Long> postIds;
    private String email;
    private String mobile;
    private Integer sex;
    private String avatar;

    // ===== 登录信息 =====
    private LocalDateTime loginDate;
    private String loginIp;

    /** 令牌版本（JWT ver claim 的吊销锚点，+1 即全端失效） */
    private Long tokenVersion;

    // ===== 构造 =====

    private User(String username, Password password, String nickname) {
        super();
        this.username = username;
        this.password = password;
        this.nickname = nickname;
        // 默认启用（由基类 StatusAggregateRoot 初始化 status）
        this.sex = GenderEnum.UNKNOWN.getCode();
    }

    // ===== 工厂方法 =====

    /**
     * 创建新用户
     *
     * <p>用户ID 由持久化层（MyBatis-Flex {@code @Id} 生成器）在 insert 时自动生成， insert 后通过 {@link
     * #assignId(UserId)} 回填到聚合根。
     *
     * @param username 用户名
     * @param password 密码值对象
     * @param nickname 昵称
     * @return 用户聚合根
     */
    public static User create(String username, Password password, String nickname) {
        return new User(username, password, nickname);
    }

    /**
     * 回填用户ID
     *
     * <p>仅在持久化层 insert 成功后调用，将 MyBatis-Flex 自动生成的 ID 回填到聚合根，并发布 {@link
     * UserCreatedEvent}。重复调用会抛出异常，防止误用。
     *
     * @param userId 用户ID
     */
    public void assignId(UserId userId) {
        if (this.userId != null) {
            throw new IllegalStateException("UserId already assigned");
        }
        this.userId = userId;
        addDomainEvent(new UserCreatedEvent(userId.getValue(), username, LocalDateTime.now()));
    }

    // ===== 业务行为 =====

    /**
     * 修改密码
     *
     * @param oldPassword 旧密码明文
     * @param newPassword 新密码明文
     * @param encryptionService 密码加密服务
     */
    public void changePassword(
            String oldPassword, String newPassword, PasswordEncryptionService encryptionService) {
        Asserts.isTrue(password.matches(oldPassword, encryptionService))
                .throwException(UserDomainException.USER_OLD_PASSWORD_ERROR);
        this.password = password.changePassword(newPassword, encryptionService);
        this.setUpdateTime(LocalDateTime.now());
        addDomainEvent(new PasswordChangedEvent(userId.getValue(), username, LocalDateTime.now()));
    }

    /**
     * 重置密码（管理员操作）
     *
     * @param newPassword 新密码明文
     * @param encryptionService 密码加密服务
     */
    public void resetPassword(String newPassword, PasswordEncryptionService encryptionService) {
        this.password = new Password(newPassword, encryptionService);
        this.setUpdateTime(LocalDateTime.now());
        addDomainEvent(new PasswordChangedEvent(userId.getValue(), username, LocalDateTime.now()));
    }

    /**
     * 校验用户状态值是否合法
     *
     * <p>User 使用 {@link UserStatusEnum}（含 LOCKED=2），覆写基类以接受 0/1/2 三个合法值
     */
    @Override
    protected void validateStatus(Integer status) {
        if (status != null) {
            // 非法值会抛 IllegalArgumentException
            UserStatusEnum.fromCode(status);
        }
    }

    /** 锁定用户 */
    public void lock() {
        changeStatus(UserStatusEnum.LOCKED.getCode());
    }

    /** 解锁用户 */
    public void unlock() {
        Asserts.isFalse(!Objects.equals(UserStatusEnum.LOCKED.getCode(), getStatus()))
                .throwException(UserDomainException.USER_OPERATE_STATUS_ERROR);
        changeStatus(UserStatusEnum.ENABLED.getCode());
    }

    /** 禁用用户 */
    public void disable() {
        changeStatus(UserStatusEnum.DISABLED.getCode());
    }

    /** 启用用户 */
    public void enable() {
        changeStatus(UserStatusEnum.ENABLED.getCode());
    }

    /**
     * 更新基本信息
     *
     * @param nickname 昵称
     * @param sex 性别
     * @param email 邮箱
     * @param mobile 手机号
     * @param remark 备注
     * @param deptId 部门ID
     * @param postIds 岗位ID列表
     */
    public void updateBasicInfo(
            String nickname,
            Integer sex,
            String email,
            String mobile,
            String remark,
            Long deptId,
            Set<Long> postIds) {
        if (nickname != null) {
            this.nickname = nickname;
        }
        if (sex != null) {
            this.sex = sex;
        }
        if (email != null) {
            this.email = email;
        }
        if (mobile != null) {
            this.mobile = mobile;
        }
        if (remark != null) {
            this.remark = remark;
        }
        if (deptId != null) {
            this.deptId = deptId;
        }
        if (postIds != null) {
            this.postIds = postIds;
        }
        this.setUpdateTime(LocalDateTime.now());
    }

    /**
     * 更新头像
     *
     * @param avatarUrl 头像URL
     */
    public void updateAvatar(String avatarUrl) {
        this.avatar = avatarUrl;
        this.setUpdateTime(LocalDateTime.now());
    }

    /**
     * 记录登录信息
     *
     * @param loginIp 登录IP
     */
    public void recordLogin(String loginIp) {
        this.loginDate = LocalDateTime.now();
        this.loginIp = loginIp;
        this.setUpdateTime(LocalDateTime.now());
    }

    /** 令牌版本 +1（踢下线/登出/泄露止损时调用，存量 JWT 因 ver 不匹配全部失效） */
    public void bumpTokenVersion() {
        this.tokenVersion = (this.tokenVersion == null ? 0L : this.tokenVersion) + 1;
        this.setUpdateTime(LocalDateTime.now());
    }

    /** 逻辑删除 */
    @Override
    public void delete() {
        super.delete();
    }

    // ===== 从数据库恢复时使用的设置方法 =====

    /** 是否启用（UserStatusEnum 语义） */
    @Override
    public boolean isEnabled() {
        return !isDeleted() && Objects.equals(UserStatusEnum.ENABLED.getCode(), getStatus());
    }

    public User setStatus(Integer status) {
        this.status = status;
        return this;
    }

    public User setSex(Integer sex) {
        this.sex = sex;
        return this;
    }

    public User setEmail(String email) {
        this.email = email;
        return this;
    }

    public User setMobile(String mobile) {
        this.mobile = mobile;
        return this;
    }

    public User setAvatar(String avatar) {
        this.avatar = avatar;
        return this;
    }

    public User setRemark(String remark) {
        this.remark = remark;
        return this;
    }

    public User setDeptId(Long deptId) {
        this.deptId = deptId;
        return this;
    }

    public User setPostIds(Set<Long> postIds) {
        this.postIds = postIds;
        return this;
    }

    public User setLoginDate(LocalDateTime loginDate) {
        this.loginDate = loginDate;
        return this;
    }

    public User setLoginIp(String loginIp) {
        this.loginIp = loginIp;
        return this;
    }

    public User setTokenVersion(Long tokenVersion) {
        this.tokenVersion = tokenVersion;
        return this;
    }
}
