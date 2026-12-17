package io.adana.infinite.framework.common.system.cache.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Data;

/**
 * 应用级覆盖全量清单（节点启动/心跳拉取）。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存覆盖清单")
public class CacheOverrideListDTO implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "应用名")
    private String appName;

    @Schema(description = "覆盖全量清单")
    private List<CacheConfigOverrideDTO> overrides;
}
