package io.adana.infinite.framework.common.system.cache.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Data;

/**
 * 缓存实例心跳 DTO（携带最新实例清单，覆盖运行期新建的缓存）。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存实例心跳")
public class CacheHeartbeatDTO implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "应用名")
    @NotEmpty(message = "应用名不能为空")
    private String appName;

    @Schema(description = "实例标识 ip:port")
    @NotEmpty(message = "实例标识不能为空")
    private String instanceId;

    @Schema(description = "租户编号")
    private Long tenantId;

    @Schema(description = "心跳时间戳(ms)")
    @NotNull(message = "心跳时间不能为空")
    private Long timestamp;

    @Schema(description = "最新实例元数据列表")
    private List<CacheInstanceInfoDTO> instances;
}
