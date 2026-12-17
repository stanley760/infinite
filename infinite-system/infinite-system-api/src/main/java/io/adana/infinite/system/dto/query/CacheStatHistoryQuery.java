package io.adana.infinite.system.dto.query;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 缓存指标历史查询。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存指标历史查询")
public class CacheStatHistoryQuery implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "应用名")
    @NotEmpty(message = "应用名不能为空")
    private String appName;

    @Schema(description = "实例标识 ip:port，空表示聚合该应用全部实例")
    private String instanceId;

    @Schema(description = "缓存组")
    private String groupName;

    @Schema(description = "缓存名称")
    @NotEmpty(message = "缓存名称不能为空")
    private String cacheName;

    @Schema(description = "开始时间")
    @NotNull(message = "开始时间不能为空")
    private LocalDateTime startTime;

    @Schema(description = "结束时间")
    @NotNull(message = "结束时间不能为空")
    private LocalDateTime endTime;
}
