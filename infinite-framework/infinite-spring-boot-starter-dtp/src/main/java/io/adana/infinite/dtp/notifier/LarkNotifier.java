package io.adana.infinite.dtp.notifier;

import io.adana.infinite.dtp.config.NotifyPlatform;
import io.adana.infinite.dtp.util.JsonUtils;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 飞书通知器，发送交互卡片消息。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public class LarkNotifier extends AbstractNotifier {

    @Override
    public String platform() {
        return "lark";
    }

    @Override
    protected String buildRequestBody(NotifyPlatform platform, AlarmMessage message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("msg_type", "interactive");
        Map<String, Object> card = new LinkedHashMap<>();
        Map<String, Object> header = new LinkedHashMap<>();
        header.put("title", Map.of("tag", "plain_text", "content", "动态线程池告警"));
        header.put("template", "red");
        card.put("header", header);
        Map<String, Object> element = new LinkedHashMap<>();
        element.put("tag", "markdown");
        element.put("content", buildMarkdownContent(message));
        card.put("elements", java.util.Collections.singletonList(element));
        body.put("card", card);
        return JsonUtils.toJson(body);
    }
}
