package io.adana.infinite.framework.rpc.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.adana.infinite.framework.common.context.ContextHolder;
import io.adana.infinite.framework.common.context.ContextInfo;
import io.adana.infinite.framework.rpc.filter.ContextPropagationConsumerFilter;
import io.adana.infinite.framework.rpc.filter.InFlightRequestFilter;
import io.adana.infinite.framework.rpc.manager.DubboGracefulShutdownManager;
import io.adana.infinite.framework.rpc.manager.DubboServiceLifecycleManager;
import java.util.HashMap;
import org.apache.dubbo.common.URL;
import org.apache.dubbo.config.ApplicationConfig;
import org.apache.dubbo.rpc.AppResponse;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.Result;
import org.apache.dubbo.rpc.RpcInvocation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.support.GenericApplicationContext;

/**
 * {@link DubboFilterChainAutoConfiguration} 的装配测试。
 *
 * <p>覆盖三组能力的装配与「开关独立性」：上下文传播（context-propagation）、访问日志（access-log）、 优雅停机 (graceful-shutdown)
 * 合并装配后，关闭任一开关不得影响其余两组（防止条件在类级耦合导致 C2 问题回潮）。
 *
 * <p>非 Web 上下文（ApplicationContextRunner 默认）同时是 C2 的回归点：三组装配均不依赖 Web 环境与 lifecycle 配置。
 *
 * @author stanley
 */
class DubboFilterChainAutoConfigurationTest {

    private final ApplicationContextRunner runner =
            new ApplicationContextRunner()
                    .withConfiguration(
                            AutoConfigurations.of(DubboFilterChainAutoConfiguration.class));

    @AfterEach
    void cleanFilterStatics() {
        ContextPropagationConsumerFilter.cleanup();
        InFlightRequestFilter.cleanup();
    }

    // ==================== 上下文传播 ====================

    @Test
    void contextPropagationCustomizerIsRegisteredInNonWebApplicationContext() {
        runner.run(
                context -> {
                    assertThat(context).hasBean("contextPropagationCustomizer");

                    ApplicationConfig config = new ApplicationConfig();
                    config.setParameters(new HashMap<>());
                    context.getBean(
                                    "contextPropagationCustomizer",
                                    DubboApplicationConfigCustomizer.class)
                            .customize(config);
                    assertThat(config.getParameters())
                            .containsEntry("infinite.context.propagation.enabled", "true");
                });
    }

    @Test
    void applicationContextIsInjectedSoConsumerFilterPropagatesContextInfo() {
        runner.withBean(
                        "testContextHolder",
                        ContextHolder.class,
                        () -> () -> new ContextInfo("42", "1", "10", "2"))
                .run(
                        context -> {
                            ContextPropagationConsumerFilter filter =
                                    new ContextPropagationConsumerFilter();
                            RpcInvocation invocation = new RpcInvocation();

                            filter.invoke(new StubInvoker(), invocation);

                            assertThat(
                                            invocation.getAttachment(
                                                    ContextPropagationConsumerFilter
                                                            .ATTACHMENT_USER_ID))
                                    .isEqualTo("42");
                            assertThat(
                                            invocation.getAttachment(
                                                    ContextPropagationConsumerFilter
                                                            .ATTACHMENT_TENANT_ID))
                                    .isEqualTo("1");
                        });
    }

    @Test
    void disablingContextPropagationKeepsOtherFilterFeaturesEnabled() {
        runner.withPropertyValues("infinite.rpc.context-propagation.enabled=false")
                .run(
                        context -> {
                            assertThat(context).doesNotHaveBean("contextPropagationCustomizer");
                            // 开关独立：其余 Filter 装配不受影响
                            assertThat(context).hasBean("accessLogCustomizer");
                            assertThat(context).hasBean("gracefulShutdownCustomizer");
                            assertThat(context).hasSingleBean(DubboGracefulShutdownManager.class);
                        });
    }

    // ==================== 访问日志 ====================

    @Test
    void accessLogCustomizerIsRegisteredByDefault() {
        runner.run(
                context -> {
                    assertThat(context).hasBean("accessLogCustomizer");

                    ApplicationConfig config = new ApplicationConfig();
                    config.setParameters(new HashMap<>());
                    context.getBean("accessLogCustomizer", DubboApplicationConfigCustomizer.class)
                            .customize(config);
                    assertThat(config.getParameters())
                            .containsEntry("infinite.access.log.enabled", "true");
                });
    }

    @Test
    void disablingAccessLogKeepsOtherFilterFeaturesEnabled() {
        runner.withPropertyValues("infinite.rpc.access-log.enabled=false")
                .run(
                        context -> {
                            assertThat(context).doesNotHaveBean("accessLogCustomizer");
                            assertThat(context).hasBean("contextPropagationCustomizer");
                            assertThat(context).hasBean("gracefulShutdownCustomizer");
                        });
    }

    // ==================== 优雅停机 ====================

    @Test
    void shutdownManagerIsAssembledInNonWebApplicationContext() {
        runner.run(
                context -> {
                    assertThat(context).hasSingleBean(DubboGracefulShutdownManager.class);
                    assertThat(context).hasBean("gracefulShutdownCustomizer");
                });
    }

    @Test
    void shutdownManagerIsWiredIntoInFlightRequestFilter() {
        runner.run(
                context -> {
                    DubboGracefulShutdownManager manager =
                            context.getBean(DubboGracefulShutdownManager.class);
                    InFlightRequestFilter filter = new InFlightRequestFilter();
                    StubInvoker invoker = new StubInvoker();
                    RpcInvocation invocation = new RpcInvocation();

                    filter.invoke(invoker, invocation);
                    assertThat(manager.getInFlightCount()).isEqualTo(1);

                    // 响应完成后计数归零（否则容器关闭时 @PreDestroy 会等满超时）
                    filter.onResponse(new AppResponse((Object) null), invoker, invocation);
                    assertThat(manager.getInFlightCount()).isZero();
                });
    }

    @Test
    void shutdownDegradesGracefullyWithoutLifecycleManager() {
        runner.run(
                context -> {
                    assertThat(context).hasSingleBean(DubboGracefulShutdownManager.class);
                    // lifecycle manager 缺失（非 Web / lifecycle 关闭）时：
                    // 不抛 NPE，仅等待在途请求后立即返回
                    context.getBean(DubboGracefulShutdownManager.class).gracefulShutdown();
                });
    }

    @Test
    void shutdownManagerIsAssembledWithLifecycleManagerWhenPresent() {
        GenericApplicationContext delegate = new GenericApplicationContext();
        delegate.refresh();
        ApplicationEventPublisher publisher = delegate;
        runner.withBean(
                        DubboServiceLifecycleManager.class,
                        () -> new DubboServiceLifecycleManager(delegate, publisher))
                .run(
                        context ->
                                assertThat(context)
                                        .hasSingleBean(DubboGracefulShutdownManager.class));
    }

    @Test
    void disablingGracefulShutdownKeepsOtherFilterFeaturesEnabled() {
        runner.withPropertyValues("infinite.rpc.graceful-shutdown.enabled=false")
                .run(
                        context -> {
                            assertThat(context).doesNotHaveBean(DubboGracefulShutdownManager.class);
                            assertThat(context).doesNotHaveBean("gracefulShutdownCustomizer");
                            assertThat(context).hasBean("contextPropagationCustomizer");
                            assertThat(context).hasBean("accessLogCustomizer");
                        });
    }

    /** 直接返回成功响应的 Invoker 桩，避免依赖 Mockito 内联 mock maker（沙箱内无法自附加 agent） */
    private static final class StubInvoker implements Invoker<Object> {
        @Override
        public Class<Object> getInterface() {
            return Object.class;
        }

        @Override
        public URL getUrl() {
            return null;
        }

        @Override
        public boolean isAvailable() {
            return true;
        }

        @Override
        public void destroy() {
            // no-op
        }

        @Override
        public Result invoke(Invocation invocation) {
            return new AppResponse((Object) null);
        }
    }
}
