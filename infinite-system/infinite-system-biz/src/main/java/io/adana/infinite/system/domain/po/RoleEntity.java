package io.adana.infinite.system.domain.po;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.web.domain.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 角色实体类
 *
 * <p>系统中的角色定义，支持数据权限控制和角色层级
 *
 * @author sakura
 * @date 2020/8/6 17:41
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_role", schema = "infinite")
@Schema(description = "角色实体")
public class RoleEntity extends BaseEntity<RoleEntity> {

    @Schema(description = "角色编码")
    @Column("role_code")
    private String roleCode;

    @Schema(description = "角色名称")
    @Column("role_name")
    private String roleName;

    @Schema(description = "角色状态：0-禁用，1-启用")
    @Column("status")
    private Integer status;

    /** 数据可见范围：0-本人可见；1-本部门及以下数据；2-本部门数据；3-自定义数据；4-所有数据 */
    @Schema(
            description = "数据范围",
            allowableValues = "0: 本人可见; 1: 本部门及以下数据; 2: 本部门数据; 3: 自定义数据; 4: 所有数据;")
    @Column("data_scope")
    private Integer dataScope;

    @Schema(description = "角色排序")
    @Column("sort")
    private Integer sort;

    @Schema(description = "角色描述")
    @Column("description")
    private String description;

    @Schema(description = "是否系统角色（系统角色不可删除）")
    @Column("is_system")
    private Integer isSystem;

    @Schema(description = "父角色ID，用于角色层级和权限继承")
    @Column("parent_id")
    private Long parentId;

    @Schema(description = "角色层级")
    @Column("level")
    private Integer level;
}
