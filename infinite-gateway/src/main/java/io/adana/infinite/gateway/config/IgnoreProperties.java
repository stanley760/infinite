package io.adana.infinite.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * @author stanley
 * @description: white-list //todo
 * @datetime 2026-04-10 16:26
 * @version: 1.0
 */
@Configuration
@RefreshScope
@ConfigurationProperties(prefix = "security.ignore")
public class IgnoreProperties
{
    /**
     * 白名单配置
     */
    private List<String> whiteUrl = new ArrayList<>();

    public List<String> getWhiteUrl() {
        return whiteUrl;
    }

    public void setWhiteUrl(List<String> whiteUrl) {
        this.whiteUrl = whiteUrl;
    }
}
