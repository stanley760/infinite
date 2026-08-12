package io.adana.infinite.dtp.notifier;

import io.adana.infinite.dtp.config.NotifyPlatform;
import io.adana.infinite.dtp.util.DingSignUtil;
import io.adana.infinite.dtp.util.JsonUtils;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 钉钉通知器，发送 Markdown 消息，支持加签。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public class DingNotifier extends AbstractNotifier {

    @Override
    public String platform() {
        return "ding";
    }

    @Override
    protected String buildUrl(NotifyPlatform platform) {
        return DingSignUtil.sign(platform.getWebhook(), platform.getSecret());
    }

    @Override
    protected String buildRequestBody(NotifyPlatform platform, AlarmMessage message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("msgtype", "markdown");
        Map<String, Object> markdown = new LinkedHashMap<>();
        markdown.put("title", "动态线程池告警");
        markdown.put("text", buildMarkdownContent(message));
        body.put("markdown", markdown);
        if (platform.getReceivers() != null && !platform.getReceivers().isEmpty()) {
            Map<String, Object> at = new LinkedHashMap<>();
            at.put("atMobiles", platform.getReceivers().split(","));
            at.put("isAtAll", false);
            body.put("at", at);
        }
        return JsonUtils.toJson(body);
    }
}
