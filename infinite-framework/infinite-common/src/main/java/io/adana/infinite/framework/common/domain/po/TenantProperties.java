package io.adana.infinite.framework.common.domain.po;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 多租户配置属性
 *
 * @author stanley
 */
@ConfigurationProperties(prefix = "infinite.tenant")
@Data
public class TenantProperties {

    /** 租户是否开启 */
    private Boolean enable = true;

    /**
     * 需要忽略多租户的请求 URL
     *
     * <p>默认情况下，每个请求需要带上 tenant-id 的请求头。但部分请求无需带上，例如短信回调、支付回调等 Open API。
     */
    private Set<String> ignoreUrls = new HashSet<>();

    /**
     * 需要忽略跨（切换）租户访问的请求
     *
     * <p>某些接口访问的是个人信息，跨租户无法获取
     */
    private Set<String> ignoreVisitUrls = Collections.emptySet();

    /**
     * 需要忽略多租户的表
     *
     * <p>默认所有表都开启多租户，需确保对应的 tenant_id 字段存在
     */
    private Set<String> ignoreTables = Collections.emptySet();

    /**
     * 需要忽略多租户的 Spring Cache 缓存
     *
     * <p>默认所有缓存都开启多租户
     */
    private Set<String> ignoreCaches = Collections.emptySet();

    /**
     * 子域名识别租户的基域名
     *
     * <p>配置后，访问 {@code {租户编码}.{base-domain}}（如 {@code acme.app.example.com}）即识别为对应租户。
     * 为空则不启用子域名识别，仅按 {@code t_tenant_domain} 的完整域名匹配。
     */
    private String baseDomain;
}
