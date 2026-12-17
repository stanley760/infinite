package io.adana.infinite.framework.common.system.cache.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Data;

/**
 * 缓存统计上报 DTO（业务应用 → system）。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存统计上报")
public class CacheStatReportDTO implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "应用名")
    @NotEmpty(message = "应用名不能为空")
    private String appName;

    @Schema(description = "实例标识 ip:port")
    @NotEmpty(message = "实例标识不能为空")
    private String instanceId;

    @Schema(description = "租户编号")
    private Long tenantId;

    @Schema(description = "统计窗口开始时间戳(ms)")
    @NotNull(message = "统计开始时间不能为空")
    private Long statStartTime;

    @Schema(description = "统计窗口结束时间戳(ms)")
    @NotNull(message = "统计结束时间不能为空")
    private Long statEndTime;

    @Schema(description = "统计项列表")
    private List<CacheStatItemDTO> stats;
}
