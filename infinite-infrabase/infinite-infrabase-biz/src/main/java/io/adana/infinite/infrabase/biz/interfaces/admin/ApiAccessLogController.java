package io.adana.infinite.infrabase.biz.interfaces.admin;

import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.infrabase.api.domain.dto.ApiAccessLogResponse;
import io.adana.infinite.infrabase.api.domain.dto.query.ApiAccessLogPageQuery;
import io.adana.infinite.infrabase.biz.application.command.logger.ApiAccessLogCommandHandler;
import io.adana.infinite.infrabase.biz.application.command.logger.ApiAccessLogDeleteCommand;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * @author stanley
 * @version v1.0
 * @date 2026/08/02 16:52
 */
@RestController
@RequestMapping("/infra/log/access")
@RequiredArgsConstructor
@Tag(name = "访问日志管理", description = "访问日志管理相关接口")
public class ApiAccessLogController {
    private final ApiAccessLogCommandHandler apiAccessLogCommandHandler;

    @DeleteMapping("/{logId}")
    @Operation(summary = "删除访问日志")
    @PreAuthorize("@ss.hasPermission('infrabase::access-log:delete')")
    public BaseResponse<Boolean> deleteLog(
            @Parameter(description = "日志ID") @PathVariable Long logId) {
        ApiAccessLogDeleteCommand command = new ApiAccessLogDeleteCommand();
        command.setLogId(logId);
        return BaseResponse.of(apiAccessLogCommandHandler.handleDelete(command), "删除操作失败");
    }

    @DeleteMapping("/batch")
    @Operation(summary = "批量删除访问日志")
    @PreAuthorize("@ss.hasPermission('infrabase::access-log:delete')")
    public BaseResponse<Boolean> deleteLogs(@RequestBody @Valid ApiAccessLogDeleteCommand command) {
        return BaseResponse.of(apiAccessLogCommandHandler.handleDelete(command), "删除操作失败");
    }

    @PostMapping("/page")
    @Operation(summary = "分页查询")
    @PreAuthorize("@ss.hasPermission('infrabase::access-log:query')")
    public BaseResponse<PageResult<ApiAccessLogResponse>> accessLogPage(
            @RequestBody @Valid ApiAccessLogPageQuery request) {
        return BaseResponse.success(apiAccessLogCommandHandler.handlePage(request));
    }
}
