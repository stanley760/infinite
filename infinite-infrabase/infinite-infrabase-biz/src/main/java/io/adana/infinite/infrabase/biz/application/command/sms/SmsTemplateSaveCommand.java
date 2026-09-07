package io.adana.infinite.infrabase.biz.application.command.sms;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import lombok.Data;

/**
 * 短信模板创建/更新命令（id 为空=创建）
 *
 * <p>保存时校验 params 与 content 占位符一致性。
 *
 * @author stanley
 */
@Data
@Schema(description = "短信模板创建/更新命令")
public class SmsTemplateSaveCommand implements Serializable {

    @Schema(description = "模板ID（更新时必填）")
    private Long id;

    @Schema(description = "模板名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "模板名称不能为空")
    private String name;

    @Schema(description = "业务编码（唯一，创建后不建议变更）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "业务编码不能为空")
    private String code;

    @Schema(description = "所属渠道ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "所属渠道不能为空")
    private Long channelId;

    @Schema(description = "厂商侧模板ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "厂商侧模板ID不能为空")
    private String providerTemplateId;

    @Schema(description = "模板内容（占位符 {code}，仅预览用）")
    private String content;

    @Schema(description = "参数名列表(JSON数组，如 [\"code\"])")
    private String params;

    @Schema(description = "状态：0-停用，1-启用")
    private Integer status;

    @Schema(description = "备注")
    private String remark;
}
