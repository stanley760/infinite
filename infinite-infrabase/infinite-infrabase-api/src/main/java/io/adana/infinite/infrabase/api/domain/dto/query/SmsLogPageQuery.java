package io.adana.infinite.infrabase.api.domain.dto.query;

import io.adana.infinite.framework.common.domain.po.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 短信发送日志分页查询
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "短信发送日志分页查询参数")
public class SmsLogPageQuery extends PageParam {

    @Schema(description = "手机号", example = "15601691300")
    private String mobile;

    @Schema(description = "模板ID")
    private Long templateId;

    @Schema(description = "发送状态：0-失败，1-成功")
    private Integer sendStatus;
}
