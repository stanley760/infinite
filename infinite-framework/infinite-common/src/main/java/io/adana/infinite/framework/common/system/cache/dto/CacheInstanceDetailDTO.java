package io.adana.infinite.framework.common.system.cache.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 缓存实例详情：元数据 + 方法声明 + 当前统计窗口瞬时值。
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "缓存实例详情")
public class CacheInstanceDetailDTO extends CacheInstanceInfoDTO {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "使用该缓存的方法声明列表")
    private List<CacheMethodDeclareDTO> declareMethods;

    @Schema(description = "当前统计窗口的瞬时指标（不清零）")
    private List<CacheStatItemDTO> currentStats;
}
