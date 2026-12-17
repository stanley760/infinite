package io.adana.infinite.framework.common.system.cache.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Data;

/**
 * 治理策略应用请求（system → 节点）：全量清单语义。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存治理策略应用请求")
public class CachePolicyApplyReqDTO implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "应用名")
    @NotEmpty(message = "应用名不能为空")
    private String appName;

    @Schema(description = "治理模式：OBSERVE/ENFORCE")
    private String mode;

    @Schema(description = "命名空间策略全量清单")
    private List<CacheNamespacePolicyDTO> policies;

    @Schema(description = "是否经广播通道同步到同应用其余节点")
    private boolean broadcast;
}
