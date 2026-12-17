package io.adana.infinite.system.dto.query;

import io.adana.infinite.framework.common.domain.po.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 缓存实例分页查询。
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "缓存实例分页查询")
public class CacheInstancePageQuery extends PageParam {

    @Schema(description = "应用名")
    private String appName;

    @Schema(description = "缓存名称（模糊）")
    private String cacheName;

    @Schema(description = "缓存类型：LOCAL/REMOTE/MIXED")
    private String cacheType;

    @Schema(description = "状态：1在线 0离线")
    private Integer status;
}
