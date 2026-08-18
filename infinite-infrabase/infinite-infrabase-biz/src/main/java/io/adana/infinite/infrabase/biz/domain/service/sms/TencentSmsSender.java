package io.adana.infinite.infrabase.biz.domain.service.sms;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 腾讯云短信发送实现
 *
 * <p>TODO: 未实现。接入腾讯云短信 SaaS 时需完成以下工作：
 *
 * <ol>
 *   <li>引入 {@code com.tencentcloudapi:tencentcloud-sdk-sms} SDK 依赖
 *   <li>在 application.yml / Nacos 配置 {@code infinite.sms.provider=tencent}
 *   <li>配置 SecretId/SecretKey/SdkAppId/SignName/TemplateId（生产环境经 KMS/环境变量注入）
 *   <li>实现 {@link #send} 方法，调用腾讯云 SendSms API
 *   <li>补充发送失败重试 + 异步发送（避免阻塞调用方线程）
 *   <li>补充短信模板变量（验证码、过期时间等）
 * </ol>
 *
 * <p>当前配置 {@code infinite.sms.provider=tencent} 时启动会抛出 {@code UnsupportedOperationException}。
 *
 * @author stanley
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "infinite.sms", name = "provider", havingValue = "tencent")
public class TencentSmsSender implements SmsSender {

    @Override
    public void send(String mobile, String code, Integer scene) {
        // TODO: 接入腾讯云短信 SDK 实现
        throw new UnsupportedOperationException(
                "TencentSmsSender 尚未实现，请配置 infinite.sms.provider=mock");
    }
}
