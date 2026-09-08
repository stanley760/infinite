package io.adana.infinite.gateway.config;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Configuration;

/**
 * 网关 CORS 配置
 *
 * <p>在 Nacos 或 application.yml 中配置：
 *
 * <pre>
 * infinite:
 *   gateway:
 *     cors:
 *       allowed-origins:
 *         - https://admin.example.com
 *         - http://localhost:8080   # 本地联调
 * </pre>
 *
 * <p>白名单为空时不输出任何 CORS 头（浏览器跨域将被拦截，非浏览器调用不受影响）； 含 "*" 表示放行任意来源 （等效回显 Origin，仅限开发环境——与
 * Allow-Credentials 组合存在 CSRF 暴露面）。
 *
 * @author stanley
 */
@Data
@Configuration
@RefreshScope
@ConfigurationProperties(prefix = "infinite.gateway.cors")
public class CorsProperties {

    /** 允许跨域的 Origin 白名单（精确匹配）；空列表 = 不启用 CORS；"*" = 任意来源（仅限开发） */
    private List<String> allowedOrigins = new ArrayList<>();
}
