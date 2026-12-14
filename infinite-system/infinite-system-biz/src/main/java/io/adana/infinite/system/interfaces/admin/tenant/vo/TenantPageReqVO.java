package io.adana.infinite.system.interfaces.admin.tenant.vo;

import io.adana.infinite.framework.common.domain.po.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 租户分页查询请求
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "租户分页查询请求")
public class TenantPageReqVO extends PageParam {

    @Schema(description = "租户名称（模糊查询）", example = "Acme")
    private String name;

    @Schema(description = "企业代码（模糊查询）", example = "acme")
    private String code;

    @Schema(description = "租户状态：0-禁用，1-启用", example = "1")
    private Integer status;
}
