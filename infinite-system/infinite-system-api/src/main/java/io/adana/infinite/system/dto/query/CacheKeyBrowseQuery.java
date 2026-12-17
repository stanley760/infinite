package io.adana.infinite.system.dto.query;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/**
 * 缓存 key 浏览查询（instanceId 为 t_cache_instance 主键）。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存 key 浏览查询")
public class CacheKeyBrowseQuery implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "缓存实例记录ID")
    @NotNull(message = "实例ID不能为空")
    private Long instanceId;

    @Schema(description = "key 前缀之后的匹配段，支持 * 通配")
    private String pattern;

    @Schema(description = "分页游标，首页为空")
    private String cursor;

    @Schema(description = "单页条数，上限 500")
    private Integer limit;

    @Schema(description = "MIXED 缓存时是否浏览本地级")
    private Boolean local;
}
