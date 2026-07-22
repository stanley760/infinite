package io.adana.infinite.system.application.command.role;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.Set;
import lombok.Data;

/** 创建角色命令 */
@Data
@Schema(description = "创建角色命令")
public class RoleCreateCommand implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "角色编码", requiredMode = Schema.RequiredMode.REQUIRED, example = "admin")
    @NotBlank(message = "角色编码不能为空")
    @Size(max = 50, message = "角色编码长度不能超过50个字符")
    private String code;

    @Schema(description = "角色名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "管理员")
    @NotBlank(message = "角色名称不能为空")
    @Size(max = 50, message = "角色名称长度不能超过50个字符")
    private String name;

    @Schema(description = "显示顺序", example = "1")
    private Integer sort;

    @Schema(description = "角色类型 (1-系统内置 2-自定义)", example = "2")
    private Integer type;

    @Schema(description = "数据权限范围 (0-本人 1-本部门及以下 2-本部门 3-自定义 4-全部)", example = "0")
    private Integer dataScope;

    @Schema(description = "数据权限部门ID集合（数据权限范围为自定义时使用）")
    private Set<Long> dataScopeDeptIds;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "操作者ID", hidden = true)
    private Long operatorId;

    @Schema(description = "操作者名称", hidden = true)
    private String operatorName;
}
