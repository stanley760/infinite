package io.adana.infinite.system.infrastructure.persistence.user;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.mybatisflex.domain.TenantBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 用户角色关联实体
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_user_role", schema = "infinite")
public class UserRoleEntity extends TenantBaseEntity<UserRoleEntity> {

    @Column("user_id")
    private Long userId;

    @Column("role_id")
    private Long roleId;
}
