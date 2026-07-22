package io.adana.infinite.system.application.command.post;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/** 创建岗位命令 */
@Data
@Schema(description = "创建岗位命令")
public class PostCreateCommand implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "岗位编码", requiredMode = Schema.RequiredMode.REQUIRED, example = "ceo")
    @NotBlank(message = "岗位编码不能为空")
    @Size(max = 50, message = "岗位编码长度不能超过50个字符")
    private String code;

    @Schema(description = "岗位名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "董事长")
    @NotBlank(message = "岗位名称不能为空")
    @Size(max = 50, message = "岗位名称长度不能超过50个字符")
    private String name;

    @Schema(description = "显示顺序", example = "1")
    private Integer sort;

    @Schema(description = "状态 (0-禁用 1-启用)", example = "1")
    private Integer status;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "操作者ID", hidden = true)
    private Long operatorId;

    @Schema(description = "操作者名称", hidden = true)
    private String operatorName;
}
