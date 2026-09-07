package io.adana.infinite.infrabase.biz.application.command.sms;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import lombok.Data;

/**
 * 短信渠道/模板删除命令
 *
 * @author stanley
 */
@Data
@Schema(description = "短信渠道/模板删除命令")
public class SmsIdCommand implements Serializable {

    @Schema(description = "ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "ID不能为空")
    private Long id;
}
