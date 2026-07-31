package io.adana.infinite.system.application.command.dept;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/**
 * 创建部门命令
 *
 * @author sakura
 */
@Data
@Schema(description = "创建部门命令")
public class DeptCreateCommand implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "部门名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "研发部")
    @NotBlank(message = "部门名称不能为空")
    @Size(max = 50, message = "部门名称长度不能超过50个字符")
    private String name;

    @Schema(description = "父部门ID (0表示根部门)", example = "0")
    private Long parentId;

    @Schema(description = "显示顺序", example = "1")
    private Integer sort;

    @Schema(description = "负责人用户ID", example = "1")
    private Long leaderUserId;

    @Schema(description = "联系电话", example = "13800138000")
    private String phone;

    @Schema(description = "邮箱", example = "dev@example.com")
    private String email;
}
