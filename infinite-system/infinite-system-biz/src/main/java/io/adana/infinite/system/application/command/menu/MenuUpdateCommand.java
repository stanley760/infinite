package io.adana.infinite.system.application.command.menu;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/** 更新菜单命令 */
@Data
@Schema(description = "更新菜单命令")
public class MenuUpdateCommand implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "菜单ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "菜单ID不能为空")
    private Long menuId;

    @Schema(description = "菜单名称", example = "用户管理")
    private String name;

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

    @Schema(description = "状态 (0-禁用 1-启用)", example = "1")
    private Integer status;

    @Schema(description = "是否可见", example = "true")
    private Boolean visible;

    @Schema(description = "操作者ID", hidden = true)
    private Long operatorId;

    @Schema(description = "操作者名称", hidden = true)
    private String operatorName;
}
