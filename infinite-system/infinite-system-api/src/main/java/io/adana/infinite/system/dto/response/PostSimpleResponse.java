package io.adana.infinite.system.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 岗位精简响应对象（用于下拉选择等场景） */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "岗位精简响应对象")
public class PostSimpleResponse implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "岗位ID")
    private Long id;

    @Schema(description = "岗位编码")
    private String code;

    @Schema(description = "岗位名称")
    private String name;

    @Schema(description = "显示顺序")
    private Integer sort;
}
