package io.adana.infinite.infrabase.biz.domain.service.sms;

import com.alibaba.fastjson.JSON;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsChannel;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsLog;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsTemplate;
import io.adana.infinite.infrabase.biz.domain.repository.SmsLogRepository;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 短信发送领域服务（模板编码化发送，参照 yudao SmsSendService）
 *
 * <p>链路：模板编码 → 模板（缓存）→ 渠道（缓存）→ Sender（工厂缓存）→ SDK 发送 → 日志落库。 渠道/模板热更新：管理端 CRUD 触发缓存广播失效，无需重启。
 *
 * @author stanley
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SmsSendDomainService {

    private final SmsConfigCache smsConfigCache;
    private final SmsSenderFactory smsSenderFactory;
    private final SmsLogRepository smsLogRepository;

    /**
     * 按模板编码发送短信
     *
     * @param templateCode 模板业务编码（如 admin_login_captcha）
     * @param mobile 手机号
     * @param params 模板参数（key 需覆盖模板参数名）
     * @param maskParams 日志参数是否脱敏（验证码场景传 true）
     */
    public void sendByCode(
            String templateCode, String mobile, Map<String, String> params, boolean maskParams) {
        // 1. 解析模板
        SmsTemplate template =
                smsConfigCache
                        .getTemplate(templateCode)
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "短信模板不存在: "
                                                        + templateCode
                                                        + "（请检查 t_infra_sms_template）"));
        if (!template.isEnabled()) {
            throw new IllegalStateException("短信模板已停用: " + templateCode);
        }

        // 2. 解析渠道
        SmsChannel channel =
                smsConfigCache
                        .getChannel(template.getChannelId())
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "短信渠道不存在: channelId=" + template.getChannelId()));
        if (!channel.isEnabled()) {
            throw new IllegalStateException("短信渠道已停用: " + channel.getName());
        }

        // 3. 组装有序参数（按模板参数名顺序，缺失即报错）
        Map<String, String> orderedParams = new LinkedHashMap<>();
        for (String name : template.paramNames()) {
            String value = params.get(name);
            if (value == null) {
                throw new IllegalStateException("短信模板参数缺失: " + templateCode + "." + name);
            }
            orderedParams.put(name, value);
        }

        // 4. 发送 + 日志（失败也落日志，含厂商错误信息）
        String logParams = maskParams ? "\"***\"" : JSON.toJSONString(orderedParams);
        try {
            smsSenderFactory
                    .getSender(channel)
                    .send(mobile, template.getProviderTemplateId(), orderedParams);
            saveLog(channel, template, mobile, logParams, "OK", null, 1);
        } catch (Exception e) {
            saveLog(channel, template, mobile, logParams, "ERROR", e.getMessage(), 0);
            throw e;
        }
    }

    private void saveLog(
            SmsChannel channel,
            SmsTemplate template,
            String mobile,
            String params,
            String apiCode,
            String apiMsg,
            int sendStatus) {
        try {
            smsLogRepository.save(
                    SmsLog.create(
                            channel.getId(),
                            template.getId(),
                            mobile,
                            params,
                            apiCode,
                            apiMsg != null && apiMsg.length() > 250
                                    ? apiMsg.substring(0, 250)
                                    : apiMsg,
                            sendStatus));
        } catch (Exception e) {
            // 日志落库失败不阻断发送主流程
            log.warn(
                    "[SmsSendDomainService] 短信日志落库失败: mobile={}, template={}",
                    mobile,
                    template.getCode(),
                    e);
        }
    }
}
