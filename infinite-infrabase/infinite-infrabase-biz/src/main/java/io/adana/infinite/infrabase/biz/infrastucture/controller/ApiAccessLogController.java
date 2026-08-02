package io.adana.infinite.infrabase.biz.infrastucture.controller;

import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.infrabase.api.domain.dto.ApiAccessLogResponse;
import io.adana.infinite.infrabase.api.domain.dto.query.ApiAccessLogPageQuery;
import io.adana.infinite.infrabase.biz.application.command.logger.ApiAccessLogCommandHandler;
import io.adana.infinite.infrabase.biz.application.command.logger.ApiAccessLogDeleteCommand;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2026/08/02 16:52
 */
@RestController
@RequestMapping("/infra/log/access")
@RequiredArgsConstructor
@Tag(name = "访问日志管理", description = "访问日志管理相关接口")
public class ApiAccessLogController {
    private final ApiAccessLogCommandHandler apiAccessLogCommandHandler;

    @DeleteMapping("/delete")
    @Operation(summary = "删除访问日志（批量）")
    public BaseResponse<Boolean> deleteLog(@RequestBody @Valid ApiAccessLogDeleteCommand command) {
        return BaseResponse.of(apiAccessLogCommandHandler.handleDelete(command), "删除操作失败");
    }

    @PostMapping("/page")
    @Operation(summary = "分页查询")
    public BaseResponse<PageResult<ApiAccessLogResponse>> accessLogPage(
            @RequestBody @Valid ApiAccessLogPageQuery request) {
        return BaseResponse.success(apiAccessLogCommandHandler.handlePage(request));
    }
}
