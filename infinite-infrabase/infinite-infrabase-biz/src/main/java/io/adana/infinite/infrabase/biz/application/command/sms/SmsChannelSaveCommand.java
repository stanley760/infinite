package io.adana.infinite.infrabase.biz.application.command.sms;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.io.Serializable;
import lombok.Data;

/**
 * 短信渠道创建/更新命令（id 为空=创建）
 *
 * <p>凭据明文传入，服务端 Jasypt 加密后存储；更新时留空表示不变更。
 *
 * @author stanley
 */
@Data
@Schema(description = "短信渠道创建/更新命令")
public class SmsChannelSaveCommand implements Serializable {

    @Schema(description = "渠道ID（更新时必填）")
    private Long id;

    @Schema(description = "渠道名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "渠道名称不能为空")
    private String name;

    @Schema(description = "厂商", requiredMode = Schema.RequiredMode.REQUIRED, example = "tencent")
    @NotBlank(message = "厂商不能为空")
    @Pattern(regexp = "mock|aliyun|tencent", message = "厂商仅支持 mock/aliyun/tencent")
    private String provider;

    @Schema(description = "凭据（明文，服务端加密存储；更新留空=不变更）")
    private String apiKey;

    @Schema(description = "密钥（明文，服务端加密存储；更新留空=不变更）")
    private String apiSecret;

    @Schema(description = "腾讯云 SdkAppId（仅腾讯）")
    private String sdkAppId;

    @Schema(description = "短信签名", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "短信签名不能为空")
    private String signName;

    @Schema(description = "状态：0-停用，1-启用")
    private Integer status;

    @Schema(description = "备注")
    private String remark;
}
