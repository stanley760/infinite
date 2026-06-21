package io.adana.infinite.gateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * 网关白名单配置。
 * <p>
 * 在 Nacos 或 application.yml 中配置：
 * <pre>
 * security:
 *   ignore:
 *     white-url:
 *       - /auth/login
 *       - /auth/register
 *       - /captcha/**
 *       - /doc.html
 *       - /webjars/**
 * </pre>
 * 匹配白名单的请求将跳过认证，直接放行。
 * <p>
 * 支持 Ant 风格路径匹配：? 单字符、* 单层路径、** 多层路径。
 *
 * @author stanley
 */
@Data
@Configuration
@RefreshScope
@ConfigurationProperties(prefix = "security.ignore")
public class IgnoreProperties {

    /**
     * 白名单 URL 列表（Ant 风格匹配）
     */
    private List<String> whiteUrl = new ArrayList<>();
}
