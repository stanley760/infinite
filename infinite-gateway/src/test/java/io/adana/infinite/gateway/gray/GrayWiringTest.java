package io.adana.infinite.gateway.gray;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

/**
 * 灰度装配冒烟测试。
 *
 * <p>背景：GrayRuleNacosConfig 曾在构造器中自调用非 static 的 @Bean 方法 grayRuleRegistry()，
 * ConfigurationClassEnhancer 拦截器在构造期尚未注入 beanFactory，导致网关启动抛 IllegalStateException。 本测试用
 * ApplicationContextRunner 做最小化装配冒烟（不启动完整应用上下文），防止同类装配回归。
 *
 * <p>infinite.gray.enabled=false 使 @PostConstruct 走“未启用”分支直接返回，不会连接 Nacos。 GrayProperties
 * 经 @EnableConfigurationProperties 注册以触发属性绑定（withBean 直接注册不绑定属性， enabled 将保持默认 true 而误连 Nacos）。
 *
 * @author stanley
 */
class GrayWiringTest {

    /** 属性绑定装配：让 infinite.gray.enabled=false 真正绑定到 GrayProperties */
    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(GrayProperties.class)
    static class GrayPropertiesBindingConfig {}

    @Test
    void grayBeansWired_singletonRegistry() {
        new ApplicationContextRunner()
                .withPropertyValues(
                        "infinite.gray.enabled=false",
                        "spring.cloud.nacos.server-addr=localhost:8848",
                        "spring.cloud.nacos.discovery.namespace=dev",
                        "spring.cloud.nacos.username=nacos",
                        "spring.cloud.nacos.password=nacos")
                .withUserConfiguration(GrayRuleNacosConfig.class, GrayPropertiesBindingConfig.class)
                .run(
                        context -> {
                            assertTrue(context.isRunning(), "上下文应正常启动");
                            assertTrue(
                                    context.containsBean("grayRuleRegistry"),
                                    "grayRuleRegistry bean 应存在");
                            // 按名称与按类型取两次，验证为同一实例（static @Bean 单例）
                            assertSame(
                                    context.getBean("grayRuleRegistry"),
                                    context.getBean(GrayRuleRegistry.class));
                            assertNotNull(context.getBean(GrayRouteResolver.class));
                        });
    }
}
