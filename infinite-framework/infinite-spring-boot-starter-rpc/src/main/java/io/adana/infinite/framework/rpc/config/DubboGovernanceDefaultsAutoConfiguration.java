package io.adana.infinite.framework.rpc.config;

import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.ConsumerConfig;
import org.apache.dubbo.config.ProviderConfig;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * Dubbo 治理参数框架级兜底配置
 *
 * <p>version/group 属于接口身份，留在 {@code @DubboService}/ {@code @DubboReference} 注解；timeout/retries
 * 等治理参数统一收敛到配置层。 本配置为所有引入 starter 的服务提供安全默认值，防止新服务漏配。
 *
 * <p>核心安全默认值：
 *
 * <ul>
 *   <li>{@code retries=0} — 关闭 failover 自动重试。非幂等写接口（如 token 签发/刷新）被重试会引发重复副作用 （refresh token
 *       rotation 场景下甚至触发 reuse-detection 误判），因此框架默认不重试； 确属幂等读的接口可在注解或 yml 中显式开启 retries
 *   <li>{@code timeout=5000} — 与既有 @DubboService 注解的历史默认一致，避免行为漂移
 * </ul>
 *
 * <p>{@code @ConditionalOnMissingBean} 保证用户自定义 Bean 或 {@code dubbo.provider.*}/{@code
 * dubbo.consumer.*} 配置（Dubbo 属性绑定作用于容器内同类型 Bean）可覆盖框架默认值。
 *
 * @author stanley
 */
@Slf4j
@AutoConfiguration
@ConditionalOnClass({ProviderConfig.class, ConsumerConfig.class})
public class DubboGovernanceDefaultsAutoConfiguration {

    /** 全局 Provider 治理兜底：不重试 + 5s 超时 */
    @Bean
    @ConditionalOnMissingBean(ProviderConfig.class)
    public ProviderConfig infiniteProviderConfig() {
        ProviderConfig config = new ProviderConfig();
        config.setRetries(0);
        config.setTimeout(5000);
        log.info("[DubboGovernance] Global ProviderConfig fallback: retries=0, timeout=5000");
        return config;
    }

    /** 全局 Consumer 治理兜底：不重试 + 5s 超时（覆盖 framework starter 中未显式声明参数的 @DubboReference） */
    @Bean
    @ConditionalOnMissingBean(ConsumerConfig.class)
    public ConsumerConfig infiniteConsumerConfig() {
        ConsumerConfig config = new ConsumerConfig();
        config.setRetries(0);
        config.setTimeout(5000);
        log.info("[DubboGovernance] Global ConsumerConfig fallback: retries=0, timeout=5000");
        return config;
    }
}
