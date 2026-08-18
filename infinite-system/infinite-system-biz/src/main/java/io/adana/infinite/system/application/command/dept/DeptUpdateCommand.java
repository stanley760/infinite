package io.adana.infinite.system.application.command.dept;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/** 更新部门命令 */
@Data
@Schema(description = "更新部门命令")
public class DeptUpdateCommand implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "部门ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "部门ID不能为空")
    private Long deptId;

    @Schema(description = "部门名称", example = "研发部")
    private String name;

    @Schema(description = "父部门 ID", example = "1024")
    private Long parentId;

    @Schema(description = "显示顺序", example = "1")
    private Integer sort;

    @Schema(description = "负责人用户ID", example = "1")
    private Long leaderUserId;

    @Schema(description = "联系电话", example = "13800138000")
    private String phone;

    @Schema(description = "邮箱", example = "dev@example.com")
    private String email;

    @Schema(description = "状态 (0-禁用 1-启用)", example = "1")
    private Integer status;

    @Schema(description = "操作者ID", hidden = true)
    private Long operatorId;

    @Schema(description = "操作者名称", hidden = true)
    private String operatorName;
}
