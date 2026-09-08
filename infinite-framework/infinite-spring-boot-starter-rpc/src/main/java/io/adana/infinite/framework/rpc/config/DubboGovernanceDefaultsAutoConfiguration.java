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
 *   <li>{@code loadbalance=infiniteGray} — 灰度负载均衡（Consumer 兜底）。无灰度标签时与 Random 完全一致， 有标签时优先路由到
 *       {@code dubbo.provider.parameters.gray-version} 匹配的灰度实例， 无匹配实例回退全量随机。 由此打通全链路灰度最后一环：
 *       网关（x-gray-version header）→ GrayContextWebFilter（web 侧捕获）→
 *       ContextPropagationConsumerFilter（attachment 透传）→ GrayLoadBalance（RPC 路由）→
 *       ContextPropagationProviderFilter（Provider 侧恢复，链式传播）。 灰度实例通过 {@code
 *       dubbo.provider.parameters.gray-version: v2} 标记（部署时注入，与网关侧 Nacos metadata version 同值）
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

    /**
     * 全局 Consumer 治理兜底：不重试 + 5s 超时 + 灰度负载均衡
     *
     * <p>覆盖 framework starter 中未显式声明参数的 {@code @DubboReference}； loadbalance=infiniteGray
     * 无灰度标签时退化为随机选择，与 Dubbo 默认 RandomLoadBalance 行为一致，可安全作为兜底
     */
    @Bean
    @ConditionalOnMissingBean(ConsumerConfig.class)
    public ConsumerConfig infiniteConsumerConfig() {
        ConsumerConfig config = new ConsumerConfig();
        config.setRetries(0);
        config.setTimeout(5000);
        config.setLoadbalance("infiniteGray");
        log.info(
                "[DubboGovernance] Global ConsumerConfig fallback: retries=0, timeout=5000,"
                        + " loadbalance=infiniteGray");
        return config;
    }
}
