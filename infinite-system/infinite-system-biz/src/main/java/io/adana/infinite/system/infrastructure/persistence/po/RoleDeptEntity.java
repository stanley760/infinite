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
 * @author sakura
 * @description: 角色与部门关系类，获取部门层级的数据权限
 * @date 2022-11-30 10:44
 * @version 1.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_role_menu", schema = "infinite")
@Schema(description = "角色与部门关系")
public class RoleDeptEntity extends BaseEntity<RoleDeptEntity> implements Serializable {

    private static final long serialVersionUID = -4114204709751455447L;

    @Schema(description = "角色主键id")
    @Column("role_id")
    private Long roleId;

    @Schema(description = "部门主键id")
    @Column("dept_id")
    private Long deptId;
}
