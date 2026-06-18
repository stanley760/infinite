package io.adana.infinite.framework.rpc.config;

import io.adana.infinite.framework.rpc.properties.DubboServiceLifecycleProperties;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.ApplicationConfig;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

/**
 * Dubbo RPC 访问日志自动配置
 * <p>
 * 当 {@code infinite.rpc.access-log.enabled=true}（默认开启）时，
 * 通过 Dubbo {@link ApplicationConfig} 注入激活参数，
 * 使 {@code RpcAccessLogFilter} 通过 {@code @Activate(value=...)} 条件激活。
 * </p>
 * <p>
 * 设置 {@code infinite.rpc.access-log.enabled=false} 可关闭访问日志记录。
 * </p>
 *
 * @author stanley
 */
@Slf4j
@Configuration
@ConditionalOnProperty(prefix = "infinite.rpc.access-log", name = "enabled",
        havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(DubboServiceLifecycleProperties.class)
public class DubboAccessLogAutoConfiguration {

    /**
     * 注入 Dubbo ApplicationConfig 激活参数
     * <p>
     * {@code RpcAccessLogFilter} 的 {@code @Activate(value="infinite.access.log.enabled")}
     * 仅在 URL 中包含此参数时才激活。本 Bean 在 ApplicationConfig.parameters 中注入该参数，
     * 使 Filter 在 enabled=true 时自动激活。
     * </p>
     */
    @Bean
    public ApplicationConfig accessLogApplicationConfig(DubboServiceLifecycleProperties properties) {
        ApplicationConfig config = new ApplicationConfig();
        Map<String, String> params = new HashMap<>();
        params.put("infinite.access.log.enabled", "true");
        config.setParameters(params);
        log.info("[RpcAccessLog] Access log enabled: {}", properties.getAccessLog().isEnabled());
        return config;
    }
}
