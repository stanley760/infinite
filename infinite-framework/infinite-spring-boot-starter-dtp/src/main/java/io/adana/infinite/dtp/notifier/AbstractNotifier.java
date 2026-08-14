package io.adana.infinite.dtp.notifier;

import io.adana.infinite.dtp.config.NotifyPlatform;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import lombok.extern.slf4j.Slf4j;

/**
 * 通知器抽象基类，封装 HTTP 发送与 Markdown 内容构建。
 *
 * <p>子类只需实现 {@link #platform()} 与 {@link #buildRequestBody(NotifyPlatform, AlarmMessage)}， 钉钉子类额外重写
 * {@link #buildUrl(NotifyPlatform)} 处理加签。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Slf4j
public abstract class AbstractNotifier implements Notifier {

    protected static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    protected final HttpClient httpClient =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    /**
     * 构建请求 URL，默认返回平台 webhook，钉钉需重写以追加加签参数。
     *
     * @param platform 平台配置
     * @return 请求 URL
     */
    protected String buildUrl(NotifyPlatform platform) {
        return platform.getWebhook();
    }

    /**
     * 构建请求体 JSON，子类实现。
     *
     * @param platform 平台配置
     * @param message 告警消息
     * @return JSON 字符串
     */
    protected abstract String buildRequestBody(NotifyPlatform platform, AlarmMessage message);

    @Override
    public void send(NotifyPlatform platform, AlarmMessage message) {
        if (platform == null || platform.getWebhook() == null || platform.getWebhook().isEmpty()) {
            log.warn("Notifier [{}] webhook is empty, skip send", platform());
            return;
        }
        try {
            String url = buildUrl(platform);
            String body = buildRequestBody(platform, message);
            HttpRequest request =
                    HttpRequest.newBuilder()
                            .uri(URI.create(url))
                            .header("Content-Type", "application/json; charset=utf-8")
                            .timeout(
                                    Duration.ofMillis(
                                            platform.getTimeout() == null
                                                    ? 5000
                                                    : platform.getTimeout()))
                            .POST(HttpRequest.BodyPublishers.ofString(body))
                            .build();
            HttpResponse<String> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn(
                        "Notifier [{}] send failed, status: {}, body: {}",
                        platform(),
                        response.statusCode(),
                        response.body());
            } else {
                log.debug(
                        "Notifier [{}] send success, tpName: {}, type: {}",
                        platform(),
                        message.getThreadPoolName(),
                        message.getNotifyType());
            }
        } catch (Exception e) {
            log.error(
                    "Notifier [{}] send error, tpName: {}",
                    platform(),
                    message.getThreadPoolName(),
                    e);
        }
    }

    /**
     * 构建通用 Markdown 文本内容，适用于钉钉/企微展示。
     *
     * @param message 告警消息
     * @return Markdown 文本
     */
    protected String buildMarkdownContent(AlarmMessage message) {
        return "### 动态线程池告警\n"
                + "- 线程池名称: "
                + nullToEmpty(message.getThreadPoolName())
                + "\n"
                + "- 线程池别名: "
                + nullToEmpty(message.getThreadPoolAliasName())
                + "\n"
                + "- 报警类型: "
                + nullToEmpty(message.getNotifyType())
                + "\n"
                + "- 报警内容: "
                + nullToEmpty(message.getContent())
                + "\n"
                + "- 核心线程数: "
                + message.getCorePoolSize()
                + "\n"
                + "- 最大线程数: "
                + message.getMaximumPoolSize()
                + "\n"
                + "- 活跃线程数: "
                + message.getActiveCount()
                + "\n"
                + "- 队列大小: "
                + message.getQueueSize()
                + "\n"
                + "- 队列容量: "
                + message.getQueueCapacity()
                + "\n"
                + "- 队列使用率: "
                + message.getQueueCapacityUsage()
                + "%\n"
                + "- 活跃度: "
                + message.getCurrentLoad()
                + "%\n"
                + "- 拒绝次数: "
                + message.getRejectCount()
                + "\n"
                + "- 执行超时: "
                + message.getRunTimeoutCount()
                + "\n"
                + "- 排队超时: "
                + message.getQueueTimeoutCount()
                + "\n"
                + "- 主机地址: "
                + nullToEmpty(message.getHost())
                + "\n"
                + "- 报警时间: "
                + LocalDateTime.now().format(TIME_FMT);
    }

    protected String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
