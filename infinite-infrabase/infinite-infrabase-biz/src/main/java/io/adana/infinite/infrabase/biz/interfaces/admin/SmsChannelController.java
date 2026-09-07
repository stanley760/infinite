package io.adana.infinite.infrabase.biz.interfaces.admin;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.infrabase.api.domain.dto.SmsChannelResponse;
import io.adana.infinite.infrabase.biz.application.command.sms.SmsChannelCommandHandler;
import io.adana.infinite.infrabase.biz.application.command.sms.SmsChannelSaveCommand;
import io.adana.infinite.infrabase.biz.application.command.sms.SmsIdCommand;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 短信渠道管理控制器
 *
 * <p>凭据写入即 Jasypt 加密，读取永不回显。
 *
 * @author stanley
 */
@RestController
@RequestMapping("/infra/sms-channel")
@RequiredArgsConstructor
@Tag(name = "短信渠道管理", description = "渠道 CRUD（凭据加密存储）")
public class SmsChannelController {

    private final SmsChannelCommandHandler smsChannelCommandHandler;

    @PostMapping
    @Operation(summary = "创建/更新渠道（id 为空=创建；凭据留空=不变更）")
    public BaseResponse<Long> save(@Valid @RequestBody SmsChannelSaveCommand cmd) {
        return BaseResponse.success(smsChannelCommandHandler.handleSave(cmd));
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除渠道")
    public BaseResponse<Boolean> delete(@Valid @RequestBody SmsIdCommand cmd) {
        return BaseResponse.of(smsChannelCommandHandler.handleDelete(cmd.getId()), "删除失败");
    }

    @GetMapping("/list")
    @Operation(summary = "渠道列表（凭据脱敏）")
    public BaseResponse<List<SmsChannelResponse>> list() {
        return BaseResponse.success(smsChannelCommandHandler.handleList());
    }
}
