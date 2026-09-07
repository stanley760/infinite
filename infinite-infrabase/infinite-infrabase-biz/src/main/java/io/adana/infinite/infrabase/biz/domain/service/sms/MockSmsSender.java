package io.adana.infinite.infrabase.biz.domain.service.sms;

import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/**
 * Mock 短信发送实现（开发环境渠道，仅记录日志，不发送真实短信）
 *
 * @author stanley
 */
@Slf4j
public class MockSmsSender implements SmsSender {

    @Override
    public void send(String mobile, String providerTemplateId, Map<String, String> params) {
        log.info(
                "[MockSmsSender] 短信发送（mock 渠道）: mobile={}, template={}",
                mobile,
                providerTemplateId);
    }
}
