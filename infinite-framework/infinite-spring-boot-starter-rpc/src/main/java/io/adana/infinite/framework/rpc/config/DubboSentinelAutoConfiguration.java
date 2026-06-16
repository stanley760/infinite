package io.adana.infinite.framework.rpc.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

/**
 * Sentinel Dubbo3 集成自动配置
 * <p>
 * 当以下条件同时满足时自动生效：
 * <ul>
 *   <li>{@code sentinel-apache-dubbo3-adapter} 在 classpath</li>
 *   <li>{@code infinite.rpc.sentinel.enabled=true}（默认开启）</li>
 * </ul>
 * </p>
 * <p>
 * <b>重要</b>：Sentinel Dubbo3 Adapter 通过 Dubbo SPI 机制自动注册以下 Filter，
 * <b>不需要本配置类做任何 Bean 注册</b>：
 * <ul>
 *   <li>{@code SentinelDubboConsumerFilter} — Consumer 侧限流、熔断</li>
 *   <li>{@code SentinelDubboProviderFilter} — Provider 侧限流、熔断</li>
 *   <li>{@code DubboAppContextFilter} — 应用上下文传播</li>
 * </ul>
 * 本配置类仅负责：
 * <ol>
 *   <li>确认 sentinel-apache-dubbo3-adapter 依赖在 classpath 上</li>
 *   <li>提供 {@code infinite.rpc.sentinel.enabled} 开关</li>
 *   <li>启动时打印集成确认日志</li>
 * </ol>
 * </p>
 * <p>
 * 使用方式：
 * <pre>
 * // 在业务模块的 pom.xml 中添加依赖即可
 * &lt;dependency&gt;
 *   &lt;groupId&gt;com.alibaba.csp&lt;/groupId&gt;
 *   &lt;artifactId&gt;sentinel-apache-dubbo3-adapter&lt;/artifactId&gt;
 *   &lt;version&gt;1.8.8&lt;/version&gt;
 * &lt;/dependency&gt;
 *
 * // 规则通过 Sentinel Dashboard 或 Nacos 数据源配置
 * // 资源名格式：接口全限定名:方法名
 * // 示例：io.adana.infinite.system.api.user.UserRpcApi:getUserDetail
 * </pre>
 * </p>
 *
 * @author stanley
 */
@Slf4j
@Configuration
@ConditionalOnClass(name = "com.alibaba.csp.sentinel.adapter.dubbo3.SentinelDubboConsumerFilter")
@ConditionalOnProperty(prefix = "infinite.rpc.sentinel", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DubboSentinelAutoConfiguration {

    public DubboSentinelAutoConfiguration() {
        log.info("[Sentinel-Dubbo3] Sentinel Dubbo3 adapter detected on classpath. " +
                "Filters auto-registered via Dubbo SPI: SentinelDubboConsumerFilter, " +
                "SentinelDubboProviderFilter, DubboAppContextFilter. " +
                "Rules can be configured via Sentinel Dashboard or Nacos data-source.");
    }
}
