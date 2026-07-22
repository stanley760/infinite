package io.adana.infinite.system.dto.query;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/** 部门列表查询 */
@Data
@Schema(description = "部门列表查询")
public class DeptListQuery implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "部门名称（模糊查询）")
    private String name;

    @Schema(description = "状态 (0-禁用 1-启用)")
    private Integer status;
}
