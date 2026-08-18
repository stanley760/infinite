package io.adana.infinite.infrabase.biz.domain.model.entity;

import io.adana.infinite.framework.web.domain.entity.AssociationEntity;
import java.time.LocalDateTime;
import lombok.Getter;

/**
 * 社交用户绑定关联实体
 *
 * <p>关联 {@code SocialUser}（聚合根）与本地系统用户（userId + userType）。 同一用户在同一社交平台类型下仅能绑定一个社交用户， 组合键为 {@code
 * (userId, userType, socialType)}。
 *
 * <p>遵循 {@code UserRole}/{@code RoleMenu} 同源设计： 无独立 id，通过组合键标识；持久化层 PO 自行管理自增主键。
 *
 * <p>绑定/换绑流程由 {@code SocialUserDomainService} 编排：先删旧绑定 → 再插入新绑定， 保证唯一性约束不被破坏。
 *
 * @author stanley
 */
@Getter
public class SocialUserBind extends AssociationEntity {

    private final Long userId;
    private final Integer userType;
    private final Long socialUserId;
    private final Integer socialType;

    /**
     * 创建新的社交用户绑定
     *
     * @param userId 本地用户编号
     * @param userType 用户类型（1=会员, 2=管理员）
     * @param socialUserId 社交用户编号（t_infra_social_user.id）
     * @param socialType 社交平台类型
     */
    public SocialUserBind(Long userId, Integer userType, Long socialUserId, Integer socialType) {
        super();
        if (userId == null || userType == null || socialUserId == null || socialType == null) {
            throw new IllegalArgumentException(
                    "UserId, UserType, SocialUserId and SocialType cannot be null");
        }
        this.userId = userId;
        this.userType = userType;
        this.socialUserId = socialUserId;
        this.socialType = socialType;
    }

    /**
     * 从数据库恢复社交用户绑定
     *
     * @param userId 本地用户编号
     * @param userType 用户类型
     * @param socialUserId 社交用户编号
     * @param socialType 社交平台类型
     * @param assignedTime 绑定时间
     */
    public SocialUserBind(
            Long userId,
            Integer userType,
            Long socialUserId,
            Integer socialType,
            LocalDateTime assignedTime) {
        super(assignedTime);
        this.userId = userId;
        this.userType = userType;
        this.socialUserId = socialUserId;
        this.socialType = socialType;
    }

    /** 组合键：同一用户在同一社交平台类型下仅能绑定一个社交用户 */
    @Override
    protected Object[] keyComponents() {
        return new Object[] {userId, userType, socialType};
    }

    @Override
    public String toString() {
        return "SocialUserBind{userId="
                + userId
                + ", userType="
                + userType
                + ", socialUserId="
                + socialUserId
                + ", socialType="
                + socialType
                + ", assignedTime="
                + getAssignedTime()
                + '}';
    }
}
