package io.adana.infinite.infrabase.api.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 短信模板 Response
 *
 * @author stanley
 */
@Data
@Schema(description = "短信模板信息")
public class SmsTemplateResponse {

    @Schema(description = "模板ID")
    private Long id;

    @Schema(description = "模板名称")
    private String name;

    @Schema(description = "业务编码（唯一）")
    private String code;

    @Schema(description = "所属渠道ID")
    private Long channelId;

    @Schema(description = "厂商侧模板ID")
    private String providerTemplateId;

    @Schema(description = "模板内容（预览用）")
    private String content;

    @Schema(description = "参数名列表(JSON数组)")
    private String params;

    @Schema(description = "状态：0-停用，1-启用")
    private Integer status;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
