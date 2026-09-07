package io.adana.infinite.infrabase.biz.domain.service.sms;

import java.util.Map;

/**
 * 短信发送者接口
 *
 * <p>实现为纯类（非 Spring Bean），由 {@link SmsSenderFactory} 按渠道行实例化并缓存： mock / aliyun（CommonRequest 通用
 * RPC）/ tencent（v20190711 API）。发送参数按模板参数名传递（阿里云序列化为 JSON 变量， 腾讯云按 params 顺序取值）。
 * 发送失败无需业务层重试：SmsCodeDomainService 已做频控清理，用户可立即重试。
 *
 * @author stanley
 */
public interface SmsSender {

    /**
     * 发送模板短信
     *
     * @param mobile 手机号（11 位裸号，实现内部处理 +86 等厂商格式）
     * @param providerTemplateId 厂商侧模板ID
     * @param params 模板参数（有序，key 为参数名）
     */
    void send(String mobile, String providerTemplateId, Map<String, String> params);
}
