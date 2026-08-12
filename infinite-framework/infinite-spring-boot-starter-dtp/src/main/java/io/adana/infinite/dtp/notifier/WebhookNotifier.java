package io.adana.infinite.dtp.notifier;

import io.adana.infinite.dtp.config.NotifyPlatform;
import io.adana.infinite.dtp.util.JsonUtils;

/**
 * 通用 Webhook 通知器，直接 POST 完整 AlarmMessage JSON。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public class WebhookNotifier extends AbstractNotifier {

    @Override
    public String platform() {
        return "webhook";
    }

    @Override
    protected String buildRequestBody(NotifyPlatform platform, AlarmMessage message) {
        return JsonUtils.toJson(message);
    }
}
