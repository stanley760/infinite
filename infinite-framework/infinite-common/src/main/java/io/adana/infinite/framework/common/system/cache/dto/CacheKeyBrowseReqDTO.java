package io.adana.infinite.framework.common.system.cache.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/**
 * key 浏览请求。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存 key 浏览请求")
public class CacheKeyBrowseReqDTO implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "缓存组")
    @NotEmpty(message = "缓存组不能为空")
    private String group;

    @Schema(description = "缓存名称")
    @NotEmpty(message = "缓存名称不能为空")
    private String cacheName;

    @Schema(description = "key 前缀之后的匹配段，支持 * 通配；空表示前缀下全量")
    private String pattern;

    @Schema(description = "分页游标，首页为空")
    private String cursor;

    @Schema(description = "单页条数，上限 500")
    private Integer limit;

    @Schema(description = "MIXED 缓存时是否浏览本地级（默认浏览远程级）")
    private Boolean local;
}
