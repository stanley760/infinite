package io.adana.infinite.infrabase.api.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 短信渠道 Response
 *
 * <p>凭据永不回显（apiSecret 打码，apiKey 仅显示前4位）。
 *
 * @author stanley
 */
@Data
@Schema(description = "短信渠道信息")
public class SmsChannelResponse {

    @Schema(description = "渠道ID")
    private Long id;

    @Schema(description = "渠道名称")
    private String name;

    @Schema(description = "厂商：mock / aliyun / tencent")
    private String provider;

    @Schema(description = "凭据（前4位 + ***，脱敏）")
    private String apiKey;

    @Schema(description = "腾讯云 SdkAppId（仅腾讯）")
    private String sdkAppId;

    @Schema(description = "短信签名")
    private String signName;

    @Schema(description = "状态：0-停用，1-启用")
    private Integer status;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
