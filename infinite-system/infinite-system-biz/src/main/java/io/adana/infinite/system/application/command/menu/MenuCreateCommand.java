package io.adana.infinite.system.application.command.menu;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/** 创建菜单命令 */
@Data
@Schema(description = "创建菜单命令")
public class MenuCreateCommand implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "菜单名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "用户管理")
    @NotBlank(message = "菜单名称不能为空")
    @Size(max = 50, message = "菜单名称长度不能超过50个字符")
    private String name;

    @Schema(description = "父菜单ID (0表示根菜单)", example = "0")
    private Long parentId;

    @Schema(
            description = "菜单类型 (0-目录 1-菜单 2-按钮)",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "1")
    @NotNull(message = "菜单类型不能为空")
    private Integer type;

    @Schema(description = "权限标识", example = "system::user:query")
    private String permission;

    @Schema(description = "显示顺序", example = "1")
    private Integer sort;

    @Schema(description = "路由路径", example = "/system/users")
    private String path;

    @Schema(description = "菜单图标", example = "user")
    private String icon;

    @Schema(description = "组件路径", example = "system/user/index")
    private String component;

    @Schema(description = "组件名称", example = "UserManagement")
    private String componentName;

    @Schema(description = "操作者ID", hidden = true)
    private Long operatorId;

    @Schema(description = "操作者名称", hidden = true)
    private String operatorName;
}
