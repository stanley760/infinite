package io.adana.infinite.dtp.notifier;

import io.adana.infinite.dtp.config.NotifyPlatform;
import io.adana.infinite.dtp.util.JsonUtils;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 企业微信通知器，发送 Markdown 消息。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public class WechatNotifier extends AbstractNotifier {

    @Override
    public String platform() {
        return "wechat";
    }

    @Override
    protected String buildRequestBody(NotifyPlatform platform, AlarmMessage message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("msgtype", "markdown");
        Map<String, Object> markdown = new LinkedHashMap<>();
        markdown.put("content", buildMarkdownContent(message));
        body.put("markdown", markdown);
        return JsonUtils.toJson(body);
    }
}
