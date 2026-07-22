package io.adana.infinite.system.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 角色精简响应对象（用于下拉选择等场景） */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "角色精简响应对象")
public class RoleSimpleResponse implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "角色ID")
    private Long id;

    @Schema(description = "角色名称")
    private String name;

    @Schema(description = "角色编码")
    private String code;

    @Schema(description = "显示顺序")
    private Integer sort;

    @Schema(description = "状态 (0-禁用 1-启用)")
    private Integer status;
}
