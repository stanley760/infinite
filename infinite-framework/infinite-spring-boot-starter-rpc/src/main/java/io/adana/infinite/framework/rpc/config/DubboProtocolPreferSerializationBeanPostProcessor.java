package io.adana.infinite.framework.rpc.config;

import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.ProtocolConfig;
import org.springframework.beans.factory.config.BeanPostProcessor;

/**
 * 为容器内所有 {@link ProtocolConfig} 应用首选序列化默认值
 *
 * <p>Dubbo 的 prefer-serialization 是协商机制（client 首选 + server 兼容 hessian2）， 切换期两种序列化并存，滚动升级安全。
 *
 * <p>执行时机：{@code postProcessAfterInitialization} — Dubbo 的属性绑定
 * （ConfigurationBeanBindingPostProcessor， BeforeInitialization 阶段）先执行， 因此用户显式配置的 {@code
 * dubbo.protocol.prefer-serialization} 优先， 仅当未设置时才应用框架默认值。
 *
 * @author stanley
 */
@Slf4j
public class DubboProtocolPreferSerializationBeanPostProcessor implements BeanPostProcessor {

    private final String prefer;

    public DubboProtocolPreferSerializationBeanPostProcessor(String prefer) {
        this.prefer = prefer;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        if (bean instanceof ProtocolConfig protocolConfig
                && protocolConfig.getPreferSerialization() == null
                && prefer != null) {
            protocolConfig.setPreferSerialization(prefer);
            log.info(
                    "[Serialization] ProtocolConfig[{}] prefer-serialization defaulted to {}",
                    beanName,
                    prefer);
        }
        return bean;
    }
}
