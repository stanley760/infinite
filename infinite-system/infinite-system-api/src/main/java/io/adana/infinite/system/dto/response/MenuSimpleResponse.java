package io.adana.infinite.system.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 菜单精简响应对象（用于角色分配菜单等场景） */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "菜单精简响应对象")
public class MenuSimpleResponse implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "菜单ID")
    private Long id;

    @Schema(description = "菜单名称")
    private String name;

    @Schema(description = "父菜单ID")
    private Long parentId;

    @Schema(description = "菜单类型 (0-目录 1-菜单 2-按钮)")
    private Integer type;

    @Schema(description = "显示顺序")
    private Integer sort;
}
