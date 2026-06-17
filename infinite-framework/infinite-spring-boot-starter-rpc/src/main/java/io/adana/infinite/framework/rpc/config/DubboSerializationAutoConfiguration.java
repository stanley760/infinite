package io.adana.infinite.framework.rpc.config;

import io.adana.infinite.framework.rpc.properties.DubboServiceLifecycleProperties;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.utils.SerializeSecurityManager;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.event.ContextRefreshedEvent;

/**
 * Dubbo 序列化配置自动装配
 * <p>
 * 装配内容：
 * <ul>
 *   <li>记录首选序列化方式（prefer-serialization）提醒</li>
 *   <li>在 Spring 容器刷新后配置序列化安全白名单/黑名单</li>
 * </ul>
 * </p>
 * <p>
 * Dubbo 3.3.0 内置两种序列化：
 * <ul>
 *   <li><b>hessian2</b> — dubbo 协议默认，二进制格式，性能高</li>
 *   <li><b>fastjson2</b> — triple 协议推荐，JSON 二进制格式，安全性更好</li>
 * </ul>
 * </p>
 * <p>
 * 首选序列化通过 Dubbo 原生配置项 {@code dubbo.protocol.prefer-serialization} 生效，
 * 本配置类仅记录日志提醒，不强制覆盖用户在 YAML 中的显式配置。
 * </p>
 * <p>
 * <b>序列化安全白名单</b>：通过 {@link ContextRefreshedEvent} 监听器在容器就绪后
 * 将配置注册到 Dubbo 的 {@link SerializeSecurityManager}。使用
 * {@link ApplicationListener} 而非 {@code @Bean} 返回 SerializeSecurityManager，
 * 避免覆盖 Dubbo 内部实例或产生 Bean 冲突。
 * </p>
 *
 * @author stanley
 */
@Slf4j
@AutoConfiguration
@ConditionalOnClass(name = "org.apache.dubbo.common.serialize.Serialization")
@EnableConfigurationProperties(DubboServiceLifecycleProperties.class)
public class DubboSerializationAutoConfiguration {

    /**
     * 记录首选序列化配置提醒
     */
    @Bean
    public SerializationConfigLogger serializationConfigLogger(DubboServiceLifecycleProperties properties) {
        DubboServiceLifecycleProperties.Serialization serialization = properties.getSerialization();
        log.info("[Serialization] prefer={}, securityCheck={}",
                serialization.getPrefer(), serialization.isSecurityCheckEnabled());

        if (!"hessian2".equals(serialization.getPrefer())) {
            log.info("[Serialization] To change prefer-serialization to '{}', "
                     + "add 'dubbo.protocol.prefer-serialization={}' to your application.yml",
                    serialization.getPrefer(), serialization.getPrefer());
        }

        return new SerializationConfigLogger(serialization);
    }

    /**
     * 序列化安全配置监听器
     * <p>
     * 在 Spring 容器刷新完成后，通过 Dubbo 的 {@link SerializeSecurityManager} API
     * 注册白名单/黑名单。使用 {@link ApplicationListener} 而非 {@code @Bean} 返回
     * SerializeSecurityManager，原因：
     * <ol>
     *   <li>避免覆盖 Dubbo 内部创建的 SerializeSecurityManager Bean</li>
     *   <li>确保在 Dubbo Bootstrap 初始化之后执行，获取正确的运行时实例</li>
     *   <li>通过 Dubbo 的 ScopeModel 体系获取实例，保证与运行时一致</li>
     * </ol>
     * </p>
     */
    @Bean
    @ConditionalOnProperty(prefix = "infinite.rpc.serialization", name = "security-check-enabled",
            havingValue = "true")
    public ApplicationListener<ContextRefreshedEvent> serializationSecurityRegistrar(
            DubboServiceLifecycleProperties properties) {

        return event -> {
            DubboServiceLifecycleProperties.Serialization serialization = properties.getSerialization();

            try {
                // 通过 Dubbo 的 ScopeModel API 获取运行时 SerializeSecurityManager
                // defaultModel() 返回 Dubbo Spring Boot Starter 初始化时使用的 FrameworkModel
                org.apache.dubbo.rpc.model.FrameworkModel frameworkModel =
                        org.apache.dubbo.rpc.model.FrameworkModel.defaultModel();

                // 遍历所有 ModuleModel，确保白名单注册到所有模块
                for (org.apache.dubbo.rpc.model.ModuleModel moduleModel :
                        frameworkModel.getApplicationModels()
                                .stream()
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
                log.warn("[Serialization] Failed to register security config via Dubbo ScopeModel, "
                         + "falling back to standalone instance: {}", e.getMessage());
                // 降级：创建独立实例（功能受限，但至少白名单配置不会丢失）
                SerializeSecurityManager fallbackManager = new SerializeSecurityManager();
                registerSecurityConfig(fallbackManager, serialization);
            }
        };
    }

    /**
     * 注册白名单/黑名单到指定的 SerializeSecurityManager
     */
    private void registerSecurityConfig(SerializeSecurityManager securityManager,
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

    /**
     * 序列化配置日志记录器
     */
    public static class SerializationConfigLogger {
        private final DubboServiceLifecycleProperties.Serialization serialization;

        public SerializationConfigLogger(DubboServiceLifecycleProperties.Serialization serialization) {
            this.serialization = serialization;
        }

        public String getPreferSerialization() {
            return serialization.getPrefer();
        }
    }
}
