package io.adana.infinite.system.infrastructure.persistence.po;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.web.domain.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 角色权限关联实体类
 *
 * <p>角色与权限的多对多关联关系
 *
 * @author sakura
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_role_permission", schema = "infinite")
@Schema(description = "角色与权限关联关系")
public class RolePermissionEntity extends BaseEntity<RolePermissionEntity> implements Serializable {

    private static final long serialVersionUID = 4043864213127743365L;

    @Schema(description = "角色主键ID")
    @Column("role_id")
    private Long roleId;

    @Schema(description = "权限主键ID")
    @Column("permission_id")
    private Long permissionId;
}
