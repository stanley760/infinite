package io.adana.infinite.system.dto.query;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/**
 * 缓存参数覆盖更新请求（null 字段不修改）。作用于该应用全部实例。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存参数覆盖更新请求")
public class CacheConfigUpdateReq implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "缓存实例记录ID（定位 app/group/name）")
    @NotNull(message = "实例ID不能为空")
    private Long instanceId;

    @Schema(description = "写入后过期时间(ms)")
    private Long expireMs;

    @Schema(description = "是否缓存 null 值")
    private Boolean cacheNullValue;

    @Schema(description = "是否开启穿透保护")
    private Boolean penetrationProtect;

    @Schema(description = "穿透保护超时(ms)")
    private Long penetrationProtectTimeoutMs;

    @Schema(description = "方法级启用开关")
    private Boolean enabled;
}
