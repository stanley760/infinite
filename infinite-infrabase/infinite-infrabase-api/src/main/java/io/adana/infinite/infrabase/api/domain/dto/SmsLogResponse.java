package io.adana.infinite.infrabase.api.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 短信发送日志 Response
 *
 * @author stanley
 */
@Data
@Schema(description = "短信发送日志信息")
public class SmsLogResponse {

    @Schema(description = "日志ID")
    private Long id;

    @Schema(description = "渠道ID")
    private Long channelId;

    @Schema(description = "模板ID")
    private Long templateId;

    @Schema(description = "手机号")
    private String mobile;

    @Schema(description = "渲染参数（验证码脱敏）")
    private String params;

    @Schema(description = "厂商返回码")
    private String apiCode;

    @Schema(description = "厂商返回信息")
    private String apiMsg;

    @Schema(description = "发送状态：0-失败，1-成功")
    private Integer sendStatus;

    @Schema(description = "发送时间")
    private LocalDateTime createTime;
}
