package io.adana.infinite.framework.common.system.cache.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Data;

/**
 * 缓存实例注册 DTO（应用启动时全量上报）。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存实例注册")
public class CacheInstanceRegisterDTO implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "应用名")
    @NotEmpty(message = "应用名不能为空")
    private String appName;

    @Schema(description = "实例标识 ip:port")
    @NotEmpty(message = "实例标识不能为空")
    private String instanceId;

    @Schema(description = "租户编号")
    private Long tenantId;

    @Schema(description = "实例元数据列表")
    private List<CacheInstanceInfoDTO> instances;
}
