package io.adana.infinite.framework.common.system.cache.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/**
 * 缓存实例元数据。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存实例元数据")
public class CacheInstanceInfoDTO implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "缓存组")
    private String group;

    @Schema(description = "缓存名称")
    private String cacheName;

    @Schema(description = "缓存类型：LOCAL/REMOTE/MIXED")
    private String cacheType;

    @Schema(description = "客户端类型：caffeine/linkedHashMap/jedis/lettuce/redisson/springdata")
    private String clientType;

    @Schema(description = "key 前缀（远程缓存）")
    private String keyPrefix;

    @Schema(description = "写入后过期时间(ms)")
    private Long expireAfterWriteMs;

    @Schema(description = "访问后过期时间(ms)")
    private Long expireAfterAccessMs;

    @Schema(description = "本地缓存最大元素数")
    private Integer localLimit;

    @Schema(description = "是否缓存 null 值")
    private Boolean cacheNullValue;

    @Schema(description = "是否开启穿透保护")
    private Boolean penetrationProtect;

    @Schema(description = "广播频道")
    private String broadcastChannel;
}
