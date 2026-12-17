package io.adana.infinite.framework.common.system.cache.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/**
 * 缓存值预览结果。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存值预览")
public class CacheValuePreviewDTO implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "完整 key")
    private String key;

    @Schema(description = "是否存在")
    private boolean exists;

    @Schema(description = "是否可预览为文本")
    private boolean previewable;

    @Schema(description = "JSON 文本（可能截断、可能脱敏）")
    private String valueJson;

    @Schema(description = "说明信息")
    private String message;

    @Schema(description = "是否截断")
    private boolean truncated;

    @Schema(description = "剩余过期毫秒")
    private Long ttlMillis;

    @Schema(description = "值大小字节")
    private Long sizeBytes;
}
