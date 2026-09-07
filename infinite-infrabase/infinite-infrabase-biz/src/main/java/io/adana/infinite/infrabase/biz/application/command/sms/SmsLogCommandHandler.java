package io.adana.infinite.infrabase.biz.application.command.sms;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.infrabase.api.domain.dto.SmsLogResponse;
import io.adana.infinite.infrabase.api.domain.dto.query.SmsLogPageQuery;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsLog;
import io.adana.infinite.infrabase.biz.domain.repository.SmsLogRepository;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * 短信发送日志命令处理器（只读分页）
 *
 * @author stanley
 */
@Component
@RequiredArgsConstructor
public class SmsLogCommandHandler {

    private final SmsLogRepository smsLogRepository;

    public PageResult<SmsLogResponse> handlePage(SmsLogPageQuery query) {
        QueryWrapper qw = QueryWrapper.create();
        if (StringUtils.isNotBlank(query.getMobile())) {
            qw.and("mobile = ?", query.getMobile());
        }
        if (query.getTemplateId() != null) {
            qw.and("template_id = ?", query.getTemplateId());
        }
        if (query.getSendStatus() != null) {
            qw.and("send_status = ?", query.getSendStatus());
        }
        qw.orderBy("id desc");
        return PageResult.of(
                smsLogRepository.page(qw, query.getPage(), query.getSize()), this::toResponse);
    }

    private SmsLogResponse toResponse(SmsLog log) {
        SmsLogResponse resp = new SmsLogResponse();
        resp.setId(log.getId());
        resp.setChannelId(log.getChannelId());
        resp.setTemplateId(log.getTemplateId());
        resp.setMobile(log.getMobile());
        resp.setParams(log.getParams());
        resp.setApiCode(log.getApiCode());
        resp.setApiMsg(log.getApiMsg());
        resp.setSendStatus(log.getSendStatus());
        resp.setCreateTime(log.getCreateTime());
        return resp;
    }
}
