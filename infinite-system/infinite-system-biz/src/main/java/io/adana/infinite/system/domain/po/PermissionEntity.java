package io.adana.infinite.system.domain.po;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.web.domain.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import io.adana.infinite.system.dto.enums.PermissionTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 权限实体类
 * <p>
 * 系统中的权限定义，包括接口权限、菜单权限、按钮权限、数据权限和字段权限
 * </p>
 *
 * @author sakura
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_permission", schema = "infinite")
@Schema(description = "权限实体")
public class PermissionEntity extends BaseEntity<PermissionEntity> {

    @Schema(description = "权限编码，如：user:add, user:delete")
    @Column("permission_code")
    private String permissionCode;

    @Schema(description = "权限名称")
    @Column("permission_name")
    private String permissionName;

    @Schema(description = "权限类型：0-接口权限，1-菜单权限，2-按钮权限，3-数据权限，4-字段权限")
    @Column("permission_type")
    private Integer permissionType;

    @Schema(description = "权限描述")
    @Column("description")
    private String description;

    @Schema(description = "所属模块")
    @Column("module")
    private String module;

    @Schema(description = "资源路径，如：/api/v1/users/**")
    @Column("resource_path")
    private String resourcePath;

    @Schema(description = "HTTP方法，如：GET, POST, PUT, DELETE，多个用逗号分隔")
    @Column("http_method")
    private String httpMethod;

    @Schema(description = "菜单ID，如果是菜单或按钮权限")
    @Column("menu_id")
    private Long menuId;

    @Schema(description = "排序")
    @Column("sort")
    private Integer sort;

    @Schema(description = "是否系统权限（系统权限不可删除）")
    @Column("is_system")
    private Integer isSystem;

    @Schema(description = "父级权限ID")
    @Column("parent_id")
    private Long parentId;
}
