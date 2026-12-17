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
 * 缓存指标历史响应（一个统计窗口一行）。
 *
 * @author stanley
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "缓存指标历史响应")
public class CacheStatHistoryResponse implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "实例标识")
    private String instanceId;

    @Schema(description = "窗口开始时间")
    private LocalDateTime statStart;

    @Schema(description = "窗口结束时间")
    private LocalDateTime statEnd;

    @Schema(description = "命中率 0~1")
    private Double hitRate;

    @Schema(description = "Get QPS")
    private Double qps;

    @Schema(description = "Put TPS")
    private Double putTps;

    @Schema(description = "平均 Get 耗时(ms)")
    private Double avgGetTime;

    @Schema(description = "平均 Put 耗时(ms)")
    private Double avgPutTime;

    @Schema(description = "命中次数")
    private Long getHitCount;

    @Schema(description = "未命中次数")
    private Long getMissCount;

    @Schema(description = "过期次数")
    private Long getExpireCount;

    @Schema(description = "Get 失败次数")
    private Long getFailCount;

    @Schema(description = "Put 成功次数")
    private Long putSuccessCount;

    @Schema(description = "Put 失败次数")
    private Long putFailCount;
}
