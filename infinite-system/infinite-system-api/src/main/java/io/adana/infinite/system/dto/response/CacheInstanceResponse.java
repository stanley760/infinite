package io.adana.infinite.system.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 缓存实例响应。
 *
 * @author stanley
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "缓存实例响应")
public class CacheInstanceResponse implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "记录ID")
    private Long id;

    @Schema(description = "应用名")
    private String appName;

    @Schema(description = "实例标识 ip:port")
    private String instanceId;

    @Schema(description = "租户编号")
    private Long tenantId;

    @Schema(description = "缓存组")
    private String groupName;

    @Schema(description = "缓存名称")
    private String cacheName;

    @Schema(description = "缓存类型：LOCAL/REMOTE/MIXED")
    private String cacheType;

    @Schema(description = "客户端类型")
    private String clientType;

    @Schema(description = "key 前缀")
    private String keyPrefix;

    @Schema(description = "写入后过期时间(ms)")
    private Long expireMs;

    @Schema(description = "状态：1在线 0离线")
    private Integer status;

    @Schema(description = "最近心跳时间")
    private LocalDateTime lastHeartbeat;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
