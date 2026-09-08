package io.adana.infinite.infrabase.biz.interfaces.admin;

import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.infrabase.api.domain.dto.SmsLogResponse;
import io.adana.infinite.infrabase.api.domain.dto.query.SmsLogPageQuery;
import io.adana.infinite.infrabase.biz.application.command.sms.SmsLogCommandHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 短信发送日志控制器（只读）
 *
 * @author stanley
 */
@RestController
@RequestMapping("/infra/sms-log")
@RequiredArgsConstructor
@Tag(name = "短信发送日志", description = "发送记录分页查询")
public class SmsLogController {

    private final SmsLogCommandHandler smsLogCommandHandler;

    @PostMapping("/page")
    @Operation(summary = "分页查询（按手机号/模板/状态）")
    @PreAuthorize("@ss.hasPermission('infrabase::sms-log:query')")
    public BaseResponse<PageResult<SmsLogResponse>> page(
            @Valid @RequestBody SmsLogPageQuery query) {
        return BaseResponse.success(smsLogCommandHandler.handlePage(query));
    }
}
