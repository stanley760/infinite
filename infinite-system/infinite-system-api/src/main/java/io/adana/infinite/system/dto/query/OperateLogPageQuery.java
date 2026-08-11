package io.adana.infinite.system.dto.query;

import io.adana.infinite.framework.common.domain.po.PageParam;
import io.adana.infinite.framework.common.utils.DateUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-07-30 9:22
 */
@Data
@Schema(description = "操作日志分页请求参数实体")
public class OperateLogPageQuery extends PageParam {

    @Schema(description = "用户编号", example = "111")
    private Long userId;

    @Schema(description = "操作模块业务编号", example = "1")
    private Long bizId;

    @Schema(description = "操作模块，模拟匹配", example = "订单")
    private String type;

    @Schema(description = "操作名，模拟匹配", example = "创建订单")
    private String subType;

    @Schema(description = "操作明细，模拟匹配", example = "修改编号为 1 的用户信息")
    private String action;

    @Schema(description = "开始时间", example = "[2022-07-01 00:00:00,2022-07-01 23:59:59]")
    @DateTimeFormat(pattern = DateUtil.DATE_TIME_PATTERN)
    private LocalDateTime[] createTime;
}
