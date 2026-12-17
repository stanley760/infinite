package io.adana.infinite.framework.common.system.cache.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/**
 * 缓存参数覆盖（P2）。null 字段表示不覆盖该项。
 *
 * <p>仅包含可热更新参数：远程/本地写入 TTL、缓存 null、穿透保护、方法级启用开关。 本地容量与序列化策略不可热改，不在本模型内。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存参数覆盖")
public class CacheConfigOverrideDTO implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "缓存组")
    @NotEmpty(message = "缓存组不能为空")
    private String group;

    @Schema(description = "缓存名称")
    @NotEmpty(message = "缓存名称不能为空")
    private String cacheName;

    @Schema(description = "写入后过期时间(ms)，null 不覆盖")
    private Long expireMs;

    @Schema(description = "是否缓存 null 值，null 不覆盖")
    private Boolean cacheNullValue;

    @Schema(description = "是否开启穿透保护，null 不覆盖")
    private Boolean penetrationProtect;

    @Schema(description = "穿透保护超时(ms)，null 不覆盖")
    private Long penetrationProtectTimeoutMs;

    @Schema(description = "方法级启用开关（作用于该缓存的全部声明方法），null 不覆盖")
    private Boolean enabled;
}
