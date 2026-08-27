package io.adana.infinite.framework.rpc.config;

import io.adana.infinite.framework.rpc.properties.DubboServiceLifecycleProperties;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.utils.SerializeSecurityManager;
import org.apache.dubbo.config.ProtocolConfig;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.core.env.Environment;

/**
 * Dubbo 序列化配置自动装配
 *
 * <p>装配内容：
 *
 * <ul>
 *   <li>自动设置首选序列化方式（prefer-serialization）— 当 prefer=fastjson2 时自动注册 ProtocolConfig
 *   <li>在 Spring 容器刷新后配置序列化安全白名单/黑名单
 * </ul>
 *
 * <p>Dubbo 3.3.0 内置两种序列化：
 *
 * <ul>
 *   <li><b>hessian2</b> — dubbo 协议默认，二进制格式，性能高
 *   <li><b>fastjson2</b> — triple 协议推荐，JSON 二进制格式，安全性更好
 * </ul>
 *
 * <p>首选序列化通过 {@code infinite.rpc.serialization.prefer} 配置：
 *
 * <ul>
 *   <li>{@code prefer=fastjson2}（默认）— Triple 协议推荐，通过 {@link
 *       DubboProtocolPreferSerializationBeanPostProcessor} 为既有 ProtocolConfig 设置默认值。 Dubbo 的
 *       prefer-serialization 为协商机制：客户端首选 fastjson2，服务端仍兼容 hessian2，滚动升级安全
 *   <li>{@code prefer=hessian2} — 回退 Dubbo 原生默认行为
 * </ul>
 *
 * <p><b>序列化安全白名单</b>：通过 {@link ContextRefreshedEvent} 监听器在容器就绪后 将配置注册到 Dubbo 的 {@link
 * SerializeSecurityManager}。使用 {@link ApplicationListener} 而非 {@code @Bean} 返回
 * SerializeSecurityManager， 避免覆盖 Dubbo 内部实例或产生 Bean 冲突。
 *
 * @author stanley
 */
@Slf4j
@AutoConfiguration
@ConditionalOnClass(value = org.apache.dubbo.common.serialize.Serialization.class)
@EnableConfigurationProperties(DubboServiceLifecycleProperties.class)
public class DubboSerializationAutoConfiguration {

    /** 记录序列化配置信息 */
    @Bean
    public SerializationConfigLogger serializationConfigLogger(
            DubboServiceLifecycleProperties properties) {
        DubboServiceLifecycleProperties.Serialization serialization = properties.getSerialization();
        log.info(
                "[Serialization] prefer={}, securityCheck={}",
                serialization.getPrefer(),
                serialization.isSecurityCheckEnabled());
        return new SerializationConfigLogger(serialization);
    }

    /**
     * 为容器内所有 {@link ProtocolConfig} Bean 应用首选序列化默认值
     *
     * <p>不注册额外的 ProtocolConfig Bean（服务 yml 通常已有 {@code dubbo.protocol.*}， 再注册一个会被 Dubbo
     * 视为双协议导出，引发端口冲突/重复暴露）， 而是通过 {@link DubboProtocolPreferSerializationBeanPostProcessor} 在既有 Bean
     * 上设置默认值：
     *
     * <ul>
     *   <li>用户显式配置 {@code dubbo.protocol.prefer-serialization} 时（属性绑定先于本处理器）， 保持用户值
     *   <li>未显式配置时，应用 {@code infinite.rpc.serialization.prefer} 的值（默认 fastjson2）
     * </ul>
     */
    @Bean
    public static DubboProtocolPreferSerializationBeanPostProcessor
            dubboProtocolPreferSerializationBeanPostProcessor(Environment environment) {
        // 直接读 Environment 而非注入 DubboServiceLifecycleProperties：
        // BeanPostProcessor 在容器早期创建，注入属性 Bean 会迫使其被提前实例化，
        // 触发 "not eligible for getting processed by all BeanPostProcessors" 警告。
        // 默认值与 DubboServiceLifecycleProperties.Serialization#prefer 保持一致（fastjson2）。
        String prefer = environment.getProperty("infinite.rpc.serialization.prefer", "fastjson2");
        return new DubboProtocolPreferSerializationBeanPostProcessor(prefer);
    }

    /**
     * 序列化安全配置监听器
     *
     * <p>在 Spring 容器刷新完成后，通过 Dubbo 的 {@link SerializeSecurityManager} API 注册白名单/黑名单。使用 {@link
     * ApplicationListener} 而非 {@code @Bean} 返回 SerializeSecurityManager，原因：
     *
     * <ol>
     *   <li>避免覆盖 Dubbo 内部创建的 SerializeSecurityManager Bean
     *   <li>确保在 Dubbo Bootstrap 初始化之后执行，获取正确的运行时实例
     *   <li>通过 Dubbo 的 ScopeModel 体系获取实例，保证与运行时一致
     * </ol>
     */
    @Bean
    @ConditionalOnProperty(
            prefix = "infinite.rpc.serialization",
            name = "security-check-enabled",
            havingValue = "true")
    public ApplicationListener<ContextRefreshedEvent> serializationSecurityRegistrar(
            DubboServiceLifecycleProperties properties) {

        return event -> {
            DubboServiceLifecycleProperties.Serialization serialization =
                    properties.getSerialization();

            try {
                // 通过 Dubbo 的 ScopeModel API 获取运行时 SerializeSecurityManager
                // defaultModel() 返回 Dubbo Spring Boot Starter 初始化时使用的 FrameworkModel
                org.apache.dubbo.rpc.model.FrameworkModel frameworkModel =
                        org.apache.dubbo.rpc.model.FrameworkModel.defaultModel();

                // 遍历所有 ModuleModel，确保白名单注册到所有模块
                for (org.apache.dubbo.rpc.model.ModuleModel moduleModel :
                        frameworkModel.getApplicationModels().stream()
                                .flatMap(app -> app.getModuleModels().stream())
                                .toList()) {

                    SerializeSecurityManager securityManager =
                            moduleModel.getBeanFactory().getBean(SerializeSecurityManager.class);
                    if (securityManager == null) {
                        continue;
                    }

                    registerSecurityConfig(securityManager, serialization);
                    // 只需注册到第一个有效实例即可，SerializeSecurityManager 的配置会在模块间同步
                    break;
                }
            } catch (Exception e) {
                log.warn(
                        "[Serialization] Failed to register security config via Dubbo ScopeModel, "
                                + "falling back to standalone instance: {}",
                        e.getMessage());
                // 降级：创建独立实例（功能受限，但至少白名单配置不会丢失）
                SerializeSecurityManager fallbackManager = new SerializeSecurityManager();
                registerSecurityConfig(fallbackManager, serialization);
            }
        };
    }

    /** 注册白名单/黑名单到指定的 SerializeSecurityManager */
    private void registerSecurityConfig(
            SerializeSecurityManager securityManager,
            DubboServiceLifecycleProperties.Serialization serialization) {
        // 注册白名单
        String[] allowList = serialization.getAllowList();
        if (allowList != null && allowList.length > 0) {
            for (String prefix : allowList) {
                securityManager.addToAllowed(prefix);
                log.debug("[Serialization] Allow: {}", prefix);
            }
            log.info("[Serialization] Registered {} allow-list prefixes", allowList.length);
        }

        // 注册黑名单
        String[] blockList = serialization.getBlockList();
        if (blockList != null && blockList.length > 0) {
            for (String className : blockList) {
                securityManager.addToDisAllowed(className);
                log.debug("[Serialization] Block: {}", className);
            }
            log.info("[Serialization] Registered {} block-list entries", blockList.length);
        }
    }

    /** 序列化配置日志记录器 */
    public static class SerializationConfigLogger {
        private final DubboServiceLifecycleProperties.Serialization serialization;

        public SerializationConfigLogger(
                DubboServiceLifecycleProperties.Serialization serialization) {
            this.serialization = serialization;
        }

        public String getPreferSerialization() {
            return serialization.getPrefer();
        }
    }
}
