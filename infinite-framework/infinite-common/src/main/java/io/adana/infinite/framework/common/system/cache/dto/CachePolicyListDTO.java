package io.adana.infinite.framework.common.system.cache.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Data;

/**
 * 应用级治理策略全量清单（模式 + 命名空间状态）。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存治理策略清单")
public class CachePolicyListDTO implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "应用名")
    private String appName;

    /** OBSERVE-观察模式（未审批只告警不拦截）；ENFORCE-强制模式（未审批绕过缓存） */
    @Schema(description = "治理模式：OBSERVE/ENFORCE")
    private String mode;

    @Schema(description = "命名空间策略全量清单")
    private List<CacheNamespacePolicyDTO> policies;
}
