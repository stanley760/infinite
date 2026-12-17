package io.adana.infinite.framework.common.system.cache.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Data;

/**
 * 覆盖应用请求（system → 节点）。overrides 为该应用的覆盖全量清单： 不在清单中的已覆盖缓存回退基线。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存覆盖应用请求")
public class CacheOverrideApplyReqDTO implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "应用名")
    @NotEmpty(message = "应用名不能为空")
    private String appName;

    @Schema(description = "覆盖全量清单")
    private List<CacheConfigOverrideDTO> overrides;

    @Schema(description = "是否经广播通道同步到同应用其余节点")
    private boolean broadcast;
}
