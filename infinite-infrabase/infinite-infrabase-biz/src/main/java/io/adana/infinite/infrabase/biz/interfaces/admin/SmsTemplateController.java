package io.adana.infinite.infrabase.biz.interfaces.admin;

import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.infrabase.api.domain.dto.SmsTemplateResponse;
import io.adana.infinite.infrabase.api.domain.dto.query.SmsTemplatePageQuery;
import io.adana.infinite.infrabase.biz.application.command.sms.SmsSendTestCommand;
import io.adana.infinite.infrabase.biz.application.command.sms.SmsTemplateCommandHandler;
import io.adana.infinite.infrabase.biz.application.command.sms.SmsTemplateSaveCommand;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 短信模板管理控制器
 *
 * <p>保存校验参数/占位符一致性；测试发送实发一条验收渠道配置。
 *
 * @author stanley
 */
@RestController
@RequestMapping("/infra/sms-template")
@RequiredArgsConstructor
@Tag(name = "短信模板管理", description = "模板 CRUD / 分页 / 测试发送")
public class SmsTemplateController {

    private final SmsTemplateCommandHandler smsTemplateCommandHandler;

    @PostMapping
    @Operation(summary = "创建/更新模板（id 为空=创建）")
    @PreAuthorize("@ss.hasPermission('infrabase::sms-template:create')")
    public BaseResponse<Long> save(@Valid @RequestBody SmsTemplateSaveCommand cmd) {
        return BaseResponse.success(smsTemplateCommandHandler.handleSave(cmd));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除模板")
    @PreAuthorize("@ss.hasPermission('infrabase::sms-template:delete')")
    public BaseResponse<Boolean> delete(@Parameter(description = "模板ID") @PathVariable Long id) {
        return BaseResponse.of(smsTemplateCommandHandler.handleDelete(id), "删除失败");
    }

    @PostMapping("/page")
    @Operation(summary = "分页查询")
    @PreAuthorize("@ss.hasPermission('infrabase::sms-template:query')")
    public BaseResponse<PageResult<SmsTemplateResponse>> page(
            @Valid @RequestBody SmsTemplatePageQuery query) {
        return BaseResponse.success(smsTemplateCommandHandler.handlePage(query));
    }

    @PostMapping("/send-test")
    @Operation(summary = "测试发送（实发一条，验收签名/模板可用性）")
    @PreAuthorize("@ss.hasPermission('infrabase::sms-template:send-test')")
    public BaseResponse<Boolean> sendTest(@Valid @RequestBody SmsSendTestCommand cmd) {
        return BaseResponse.of(smsTemplateCommandHandler.handleSendTest(cmd), "测试发送失败");
    }
}
