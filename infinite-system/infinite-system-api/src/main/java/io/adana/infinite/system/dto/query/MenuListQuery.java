package io.adana.infinite.system.dto.query;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/** 菜单列表查询 */
@Data
@Schema(description = "菜单列表查询")
public class MenuListQuery implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "菜单名称（模糊查询）")
    private String name;

    @Schema(description = "状态 (0-禁用 1-启用)")
    private Integer status;

    @Schema(description = "菜单类型 (0-目录 1-菜单 2-按钮)")
    private Integer type;
}
