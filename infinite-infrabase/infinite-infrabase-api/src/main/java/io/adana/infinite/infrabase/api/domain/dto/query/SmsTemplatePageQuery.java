package io.adana.infinite.infrabase.api.domain.dto.query;

import io.adana.infinite.framework.common.domain.po.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 短信模板分页查询
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "短信模板分页查询参数")
public class SmsTemplatePageQuery extends PageParam {

    @Schema(description = "业务编码，模糊匹配", example = "login")
    private String code;

    @Schema(description = "模板名称，模糊匹配")
    private String name;

    @Schema(description = "状态：0-停用，1-启用")
    private Integer status;
}
