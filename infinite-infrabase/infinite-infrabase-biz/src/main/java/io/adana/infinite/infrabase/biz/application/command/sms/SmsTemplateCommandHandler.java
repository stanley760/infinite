package io.adana.infinite.infrabase.biz.application.command.sms;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.infrabase.api.domain.dto.SmsTemplateResponse;
import io.adana.infinite.infrabase.api.domain.dto.query.SmsTemplatePageQuery;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsTemplate;
import io.adana.infinite.infrabase.biz.domain.repository.SmsChannelRepository;
import io.adana.infinite.infrabase.biz.domain.repository.SmsTemplateRepository;
import io.adana.infinite.infrabase.biz.domain.service.sms.SmsConfigCache;
import io.adana.infinite.infrabase.biz.domain.service.sms.SmsSendDomainService;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * 短信模板命令处理器
 *
 * <p>保存时校验：业务编码唯一、渠道存在、params 与 content 占位符一致。 测试发送以参数名填充测试值（123456）实发一条。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SmsTemplateCommandHandler {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-zA-Z][a-zA-Z0-9_]*)}");

    private final SmsTemplateRepository smsTemplateRepository;
    private final SmsChannelRepository smsChannelRepository;
    private final SmsConfigCache smsConfigCache;
    private final SmsSendDomainService smsSendDomainService;

    public Long handleSave(SmsTemplateSaveCommand cmd) {
        // 1. 业务编码唯一
        if (smsTemplateRepository.existsByCodeAndIdNot(cmd.getCode(), cmd.getId())) {
            throw new IllegalStateException("短信模板业务编码已存在: " + cmd.getCode());
        }
        // 2. 渠道存在
        smsChannelRepository
                .findById(cmd.getChannelId())
                .orElseThrow(() -> new IllegalStateException("短信渠道不存在: " + cmd.getChannelId()));

        String params =
                cmd.getParams() == null || cmd.getParams().isBlank() ? "[]" : cmd.getParams();
        validateParamsConsistency(cmd.getContent(), params);

        SmsTemplate template =
                cmd.getId() != null
                        ? smsTemplateRepository
                                .findById(cmd.getId())
                                .orElseThrow(
                                        () -> new IllegalStateException("短信模板不存在: " + cmd.getId()))
                        : SmsTemplate.create(
                                cmd.getName(),
                                cmd.getCode(),
                                cmd.getChannelId(),
                                cmd.getProviderTemplateId(),
                                cmd.getContent() == null ? "" : cmd.getContent(),
                                params,
                                cmd.getStatus() == null ? 1 : cmd.getStatus(),
                                cmd.getRemark());
        if (cmd.getId() != null) {
            template.setName(cmd.getName());
            template.setCode(cmd.getCode());
            template.setChannelId(cmd.getChannelId());
            template.setProviderTemplateId(cmd.getProviderTemplateId());
            template.setContent(cmd.getContent() == null ? "" : cmd.getContent());
            template.setParams(params);
            template.setStatus(cmd.getStatus() == null ? 1 : cmd.getStatus());
            template.setRemark(cmd.getRemark());
        }
        smsTemplateRepository.save(template);
        smsConfigCache.invalidateAndBroadcast();
        return template.getId();
    }

    public Boolean handleDelete(Long id) {
        boolean deleted = smsTemplateRepository.deleteById(id);
        smsConfigCache.invalidateAndBroadcast();
        return deleted;
    }

    public PageResult<SmsTemplateResponse> handlePage(SmsTemplatePageQuery query) {
        QueryWrapper qw = QueryWrapper.create();
        if (StringUtils.isNotBlank(query.getCode())) {
            qw.and("code like ?", "%" + query.getCode() + "%");
        }
        if (StringUtils.isNotBlank(query.getName())) {
            qw.and("name like ?", "%" + query.getName() + "%");
        }
        if (query.getStatus() != null) {
            qw.and("status = ?", query.getStatus());
        }
        Page<SmsTemplate> page = smsTemplateRepository.page(qw, query.getPage(), query.getSize());
        return PageResult.of(
                page,
                template -> {
                    SmsTemplateResponse resp = new SmsTemplateResponse();
                    resp.setId(template.getId());
                    resp.setName(template.getName());
                    resp.setCode(template.getCode());
                    resp.setChannelId(template.getChannelId());
                    resp.setProviderTemplateId(template.getProviderTemplateId());
                    resp.setContent(template.getContent());
                    resp.setParams(template.getParams());
                    resp.setStatus(template.getStatus());
                    resp.setRemark(template.getRemark());
                    return resp;
                });
    }

    /** 测试发送：按模板参数名填充测试值实发一条（验收签名/模板可用性） */
    public Boolean handleSendTest(SmsSendTestCommand cmd) {
        SmsTemplate template =
                smsTemplateRepository
                        .findById(cmd.getTemplateId())
                        .orElseThrow(
                                () -> new IllegalStateException("短信模板不存在: " + cmd.getTemplateId()));
        Map<String, String> testParams = new HashMap<>();
        template.paramNames().forEach(name -> testParams.put(name, "123456"));
        smsSendDomainService.sendByCode(template.getCode(), cmd.getMobile(), testParams, false);
        return true;
    }

    /** params 与 content 占位符一致性校验（content 为空时跳过） */
    private void validateParamsConsistency(String content, String params) {
        if (StringUtils.isBlank(content)) {
            return;
        }
        java.util.Set<String> placeholders = new java.util.HashSet<>();
        Matcher matcher = PLACEHOLDER.matcher(content);
        while (matcher.find()) {
            placeholders.add(matcher.group(1));
        }
        java.util.Set<String> paramNames =
                new java.util.HashSet<>(com.alibaba.fastjson.JSON.parseArray(params, String.class));
        if (!placeholders.equals(paramNames)) {
            throw new IllegalStateException(
                    "模板参数与内容占位符不一致: content 占位符 " + placeholders + " vs params " + paramNames);
        }
    }
}
