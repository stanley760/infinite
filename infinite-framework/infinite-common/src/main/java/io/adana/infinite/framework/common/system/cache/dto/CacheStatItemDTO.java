package io.adana.infinite.framework.common.system.cache.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/**
 * 单个缓存实例的统计项（一个统计窗口）。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存统计项")
public class CacheStatItemDTO implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "缓存组")
    private String group;

    @Schema(description = "缓存名称（多级缓存带 _local/_remote 后缀）")
    private String cacheName;

    @Schema(description = "命中次数")
    private long getHitCount;

    @Schema(description = "未命中次数")
    private long getMissCount;

    @Schema(description = "过期次数")
    private long getExpireCount;

    @Schema(description = "Get 失败次数")
    private long getFailCount;

    @Schema(description = "Put 成功次数")
    private long putSuccessCount;

    @Schema(description = "Put 失败次数")
    private long putFailCount;

    @Schema(description = "Remove 成功次数")
    private long removeSuccessCount;

    @Schema(description = "Remove 失败次数")
    private long removeFailCount;

    @Schema(description = "Load 成功次数")
    private long loadSuccessCount;

    @Schema(description = "Load 失败次数")
    private long loadFailCount;

    @Schema(description = "平均 Get 耗时(ms)")
    private double avgGetTime;

    @Schema(description = "平均 Put 耗时(ms)")
    private double avgPutTime;

    @Schema(description = "平均 Remove 耗时(ms)")
    private double avgRemoveTime;

    @Schema(description = "平均 Load 耗时(ms)")
    private double avgLoadTime;

    @Schema(description = "命中率 0~1")
    private double hitRate;

    @Schema(description = "Get QPS")
    private double qps;

    @Schema(description = "Put TPS")
    private double putTps;
}
