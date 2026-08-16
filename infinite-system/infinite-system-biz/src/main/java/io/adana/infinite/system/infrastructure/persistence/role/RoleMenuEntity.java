package io.adana.infinite.system.infrastructure.persistence.role;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.mybatisflex.domain.TenantBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 角色菜单关联实体
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_role_menu", schema = "infinite")
public class RoleMenuEntity extends TenantBaseEntity<RoleMenuEntity> {

    @Column("role_id")
    private Long roleId;

    @Column("menu_id")
    private Long menuId;
}
