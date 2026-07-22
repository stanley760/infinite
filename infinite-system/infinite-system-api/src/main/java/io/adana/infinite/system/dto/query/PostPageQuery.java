package io.adana.infinite.system.dto.query;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/** 岗位分页查询 */
@Data
@Schema(description = "岗位分页查询")
public class PostPageQuery implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "页码", example = "1")
    private Integer pageNum = 1;

    @Schema(description = "每页大小", example = "10")
    private Integer pageSize = 10;

    @Schema(description = "岗位名称（模糊查询）")
    private String name;

    @Schema(description = "岗位编码（模糊查询）")
    private String code;

    @Schema(description = "状态 (0-禁用 1-启用)")
    private Integer status;
}
