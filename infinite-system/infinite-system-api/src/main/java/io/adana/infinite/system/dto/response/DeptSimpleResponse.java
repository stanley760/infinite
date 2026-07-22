package io.adana.infinite.system.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 部门精简响应对象（用于下拉选择等场景） */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "部门精简响应对象")
public class DeptSimpleResponse implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "部门ID")
    private Long id;

    @Schema(description = "部门名称")
    private String name;

    @Schema(description = "父部门ID")
    private Long parentId;

    @Schema(description = "显示顺序")
    private Integer sort;
}
