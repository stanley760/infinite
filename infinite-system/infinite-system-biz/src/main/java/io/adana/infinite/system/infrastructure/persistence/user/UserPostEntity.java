package io.adana.infinite.system.infrastructure.persistence.user;

import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.mybatisflex.domain.TenantBaseEntity;
import io.adana.infinite.system.infrastructure.persistence.post.PostEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 用户岗位关联表
 *
 * @author stanley
 * @version 1.0
 * @date 2026-07-23 15:07
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_sys_user_post", schema = "infinite")
public class UserPostEntity extends TenantBaseEntity<UserPostEntity> {
    /**
     * 用户 ID
     *
     * <p>关联 {@link UserEntity#getId()}
     */
    private Long userId;

    /**
     * 角色 ID
     *
     * <p>关联 {@link PostEntity#getId()}
     */
    private Long postId;
}
