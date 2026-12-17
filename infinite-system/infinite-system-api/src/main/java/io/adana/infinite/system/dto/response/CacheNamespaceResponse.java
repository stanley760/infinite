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
 * 缓存命名空间审批响应（P3）。
 *
 * @author stanley
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "缓存命名空间审批响应")
public class CacheNamespaceResponse implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "记录ID")
    private Long id;

    @Schema(description = "应用名")
    private String appName;

    @Schema(description = "缓存组")
    private String groupName;

    @Schema(description = "缓存名称")
    private String cacheName;

    @Schema(description = "审批状态：0待审批 1已批准 2已拒绝 3已禁用")
    private Integer status;

    @Schema(description = "申请理由")
    private String applyReason;

    @Schema(description = "审批人ID")
    private Long approverId;

    @Schema(description = "审批时间")
    private LocalDateTime approveTime;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
