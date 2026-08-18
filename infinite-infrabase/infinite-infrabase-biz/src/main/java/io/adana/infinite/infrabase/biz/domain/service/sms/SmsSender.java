package io.adana.infinite.infrabase.biz.domain.service.sms;

/**
 * 短信发送者接口
 *
 * <p>当前实现：{@code MockSmsSender}（仅日志，不发送真实短信）。
 *
 * <p>TODO: 切换阿里云/腾讯云短信 SaaS 时，新增 {@code AliyunSmsSender} / {@code TencentSmsSender} 实现， 通过
 * {@code @ConditionalOnProperty(prefix="infinite.sms", name="provider")} 切换。 验证码生成/校验逻辑无需改动。
 *
 * @author stanley
 */
public interface SmsSender {

    /**
     * 发送短信验证码
     *
     * @param mobile 手机号
     * @param code 验证码
     * @param scene 场景类型
     */
    void send(String mobile, String code, Integer scene);
}
