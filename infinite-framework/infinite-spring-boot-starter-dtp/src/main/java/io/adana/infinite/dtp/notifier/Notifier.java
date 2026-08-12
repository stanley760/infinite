package io.adana.infinite.dtp.notifier;

import io.adana.infinite.dtp.config.NotifyPlatform;

/**
 * 通知器接口，不同办公平台（钉钉/企微/飞书/Webhook）各自实现。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public interface Notifier {

    /**
     * 平台标识，对应 {@link NotifyPlatform#getPlatform()}。
     *
     * @return 平台标识
     */
    String platform();

    /**
     * 发送告警消息到指定平台。
     *
     * @param platform 平台配置
     * @param message  告警消息
     */
    void send(NotifyPlatform platform, AlarmMessage message);
}
