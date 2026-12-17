package io.adana.infinite.framework.common.system.cache.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Data;

/**
 * key 浏览分页结果。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存 key 分页结果")
public class CacheKeyPageDTO implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "key 列表")
    private List<KeyItem> keys;

    @Schema(description = "下一页游标，null 表示没有更多")
    private String nextCursor;

    @Schema(description = "是否还有更多")
    private boolean hasMore;

    @Data
    @Schema(description = "key 元信息")
    public static class KeyItem implements Serializable {

        @Serial private static final long serialVersionUID = 1L;

        @Schema(description = "完整 key（含实例前缀）")
        private String key;

        @Schema(description = "剩余过期毫秒；-1 永不过期；null 未知")
        private Long ttlMillis;

        @Schema(description = "值大小字节；null 未知")
        private Long sizeBytes;
    }
}
