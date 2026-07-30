package io.adana.infinite.system.dto.query;

import io.adana.infinite.framework.common.domain.po.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 角色分页查询
 *
 * @author ss
 */
@Data
@Schema(description = "角色分页查询")
public class RolePageQuery extends PageParam {

    @Schema(description = "角色名称（模糊查询）")
    private String name;

    @Schema(description = "角色编码（模糊查询）")
    private String code;

    @Schema(description = "状态 (0-禁用 1-启用)")
    private Integer status;
}
