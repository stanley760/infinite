package io.adana.infinite.infrabase.api.domain.dto.query;

import io.adana.infinite.framework.common.domain.po.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static io.adana.infinite.framework.common.utils.DateUtil.DATE_TIME_PATTERN;

/**
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-11 9:30
 */
@Data
@Schema(description = "访问错误日志分页请求参数实体")
public class ApiErrorLogPageQuery extends PageParam {


    @Schema(description = "用户编号", example = "666")
    private Long userId;

    @Schema(description = "用户类型", example = "1")
    private Integer userType;

    @Schema(description = "应用名", example = "dashboard")
    private String applicationName;

    @Schema(description = "请求地址", example = "/xx/yy")
    private String requestUrl;

    @DateTimeFormat(pattern = DATE_TIME_PATTERN)
    @Schema(description = "异常发生时间")
    private LocalDateTime[] exceptionTime;

    @Schema(description = "处理状态", example = "0")
    private Integer processStatus;
}
