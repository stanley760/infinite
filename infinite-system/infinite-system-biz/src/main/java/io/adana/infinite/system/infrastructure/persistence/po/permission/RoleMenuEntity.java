package io.adana.infinite.system.infrastructure.persistence.po.permission;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.web.domain.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @author ywb
 * @description: 角色与菜单关系
 * @date 2022-11-28 17:19
 * @version 1.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_role_menu", schema = "infinite")
@Schema(description = "角色与菜单关系")
public class RoleMenuEntity extends BaseEntity<RoleMenuEntity> implements Serializable {

    private static final long serialVersionUID = -1189929955066400632L;

    @Schema(description = "角色主键id")
    @Column("role_id")
    private Long roleId;

    @Schema(description = "菜单主键id")
    @Column("menu_id")
    private Long menuId;
}
