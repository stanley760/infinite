package io.adana.infinite.system.dto.query;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/**
 * 应用级治理模式切换请求（OBSERVE/ENFORCE）。
 *
 * @author stanley
 */
@Data
@Schema(description = "治理模式切换请求")
public class CacheGovernanceModeReq implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "应用名")
    @NotEmpty(message = "应用名不能为空")
    private String appName;

    @Schema(description = "治理模式：OBSERVE/ENFORCE")
    @NotEmpty(message = "治理模式不能为空")
    private String mode;
}
