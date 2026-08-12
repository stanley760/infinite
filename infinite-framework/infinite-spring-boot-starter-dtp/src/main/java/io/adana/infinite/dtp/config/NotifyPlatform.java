package io.adana.infinite.dtp.config;

import lombok.Data;

/**
 * 报警平台配置，对应一个办公平台 webhook（钉钉 / 企微 / 飞书 / 通用 Webhook）。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Data
public class NotifyPlatform {

    /**
     * 平台标识：ding / wechat / lark / webhook。
     */
    private String platform;

    /**
     * 平台编号，用于线程池 notifyItems 中按 id 引用平台。
     */
    private String platformId;

    /**
     * webhook 地址。
     */
    private String webhook;

    /**
     * 钉钉加签密钥。
     */
    private String secret;

    /**
     * 接收人（按平台格式，如钉钉手机号逗号分隔）。
     */
    private String receivers;

    /**
     * 平台 token（企微 / 飞书等）。
     */
    private String token;

    /**
     * 报警静默期（秒），覆盖默认值。
     */
    private Integer silencePeriod;

    /**
     * 发送超时（毫秒）。
     */
    private Integer timeout = 5000;
}
