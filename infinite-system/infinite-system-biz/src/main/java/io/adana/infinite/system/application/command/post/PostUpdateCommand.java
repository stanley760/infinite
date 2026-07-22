package io.adana.infinite.system.application.command.post;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/** 更新岗位命令 */
@Data
@Schema(description = "更新岗位命令")
public class PostUpdateCommand implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "岗位ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "岗位ID不能为空")
    private Long postId;

    @Schema(description = "岗位编码", example = "ceo")
    private String code;

    @Schema(description = "岗位名称", example = "董事长")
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
