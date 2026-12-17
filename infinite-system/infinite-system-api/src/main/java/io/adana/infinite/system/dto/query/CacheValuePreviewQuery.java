package io.adana.infinite.system.dto.query;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/**
 * 缓存值预览查询。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存值预览查询")
public class CacheValuePreviewQuery implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "缓存实例记录ID")
    @NotNull(message = "实例ID不能为空")
    private Long instanceId;

    @Schema(description = "完整 key")
    @NotEmpty(message = "key不能为空")
    private String key;
}
