package io.adana.infinite.framework.rpc.config;

import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.ConsumerConfig;
import org.apache.dubbo.config.ProviderConfig;
import org.springframework.beans.factory.config.BeanPostProcessor;

/**
 * 为既有 ProviderConfig/ConsumerConfig 追加 Sentinel Filter 排除标记
 *
 * <p>当 {@code infinite.rpc.sentinel.enabled=false} 时，Dubbo SPI 仍会自动激活 Sentinel Dubbo3 Filter。 本处理器在
 * ProviderConfig/ConsumerConfig Bean 初始化后，向其 {@code filter} 属性追加排除标记 （{@code
 * -sentinel.dubbo.provider.filter} / {@code -sentinel.dubbo.consumer.filter}）， 使 Dubbo 在加载 Filter
 * 链时跳过 Sentinel Filter。
 *
 * <p>不创建新的 ProviderConfig/ConsumerConfig Bean，避免与治理兜底 Bean 冲突。 既有 filter 值会被保留，排除标记追加到末尾。
 *
 * @author stanley
 */
@Slf4j
public class SentinelFilterExclusionBeanPostProcessor implements BeanPostProcessor {

    private static final String PROVIDER_FILTER = "sentinel.dubbo.provider.filter";
    private static final String CONSUMER_FILTER = "sentinel.dubbo.consumer.filter";

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        if (bean instanceof ProviderConfig config) {
            String updated = appendExclude(config.getFilter(), PROVIDER_FILTER);
            config.setFilter(updated);
            log.info(
                    "[Sentinel-Dubbo3] Excluded provider filter '{}' on bean '{}'",
                    PROVIDER_FILTER,
                    beanName);
        } else if (bean instanceof ConsumerConfig config) {
            String updated = appendExclude(config.getFilter(), CONSUMER_FILTER);
            config.setFilter(updated);
            log.info(
                    "[Sentinel-Dubbo3] Excluded consumer filter '{}' on bean '{}'",
                    CONSUMER_FILTER,
                    beanName);
        }
        return bean;
    }

    /**
     * 追加 {@code -filterName} 到既有 filter 字符串，幂等（已存在则不重复追加）
     *
     * <p>Dubbo filter 配置语法：逗号分隔，{@code -} 前缀表示排除
     */
    private String appendExclude(String existing, String filterName) {
        String excludeToken = "-" + filterName;
        if (existing == null || existing.isBlank()) {
            return excludeToken;
        }
        if (existing.contains(excludeToken)) {
            return existing;
        }
        return existing + "," + excludeToken;
    }
}
