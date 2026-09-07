package io.adana.infinite.infrabase.biz.infrastructure.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 短信配置（前缀 infinite.sms）
 *
 * <p>渠道/模板/凭据均由数据库驱动（t_infra_sms_channel / t_infra_sms_template，管理端 CRUD 热更新）， 本配置仅保留开发兜底开关： {@code
 * provider=mock}（默认）时验证码固定 1234 且不进入发送链路；置为其他值则走 DB 渠道真实发送。
 *
 * @author stanley
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "infinite.sms")
public class SmsProperties {

    /** 短信提供者：mock（默认，不发真实短信）/ 其他任意值（走 DB 渠道） */
    private String provider = "mock";

    /** 是否处于 mock 模式（不发送真实短信） */
    public boolean isMockMode() {
        return "mock".equalsIgnoreCase(provider);
    }
}
