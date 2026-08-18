package io.adana.infinite.infrabase.biz.domain.service.sms;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Mock 短信发送实现（开发环境用）
 *
 * <p>仅记录日志，不发送真实短信。生产环境配置 {@code infinite.sms.provider=aliyun} 或 {@code tencent} 切换真实实现。
 *
 * @author stanley
 */
@Slf4j
@Component
@ConditionalOnProperty(
        prefix = "infinite.sms",
        name = "provider",
        havingValue = "mock",
        matchIfMissing = true)
public class MockSmsSender implements SmsSender {

    @Override
    public void send(String mobile, String code, Integer scene) {
        log.info("[MockSmsSender] 短信发送（mock）: mobile={}, code={}, scene={}", mobile, code, scene);
    }
}
