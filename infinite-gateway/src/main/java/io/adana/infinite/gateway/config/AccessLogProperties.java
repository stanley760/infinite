package io.adana.infinite.gateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Configuration;

/**
 * 网关访问日志配置
 *
 * <p>在 Nacos 或 application.yml 中配置：
 *
 * <pre>
 * infinite:
 *   gateway:
 *     access-log:
 *       include-request-body: true
 *       include-response-body: true
 *       max-body-length: 2048
 *       body-cache-limit: 65536
 * </pre>
 *
 * <p>安全约束：请求/响应体中的敏感字段（password/token/secret/captcha 等）始终脱敏， 与开关无关；超过 body-cache-limit 的 body
 * 不缓存不记录，防止内存放大与日志膨胀。
 *
 * @author stanley
 */
@Data
@Configuration
@RefreshScope
@ConfigurationProperties(prefix = "infinite.gateway.access-log")
public class AccessLogProperties {

    /** 是否记录请求体（敏感字段仍会脱敏） */
    private boolean includeRequestBody = true;

    /** 是否记录响应体（敏感字段仍会脱敏） */
    private boolean includeResponseBody = true;

    /** 记录到日志的 body 最大长度（字符），超出截断并追加截断标记 */
    private int maxBodyLength = 2048;

    /** 请求/响应体缓存上限（字节），超过则跳过缓存与记录（防内存放大） */
    private int bodyCacheLimit = 65536;
}
