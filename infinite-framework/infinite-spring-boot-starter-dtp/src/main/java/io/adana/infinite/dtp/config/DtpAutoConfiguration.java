package io.adana.infinite.dtp.config;

import io.adana.infinite.dtp.adapter.DtpAdapter;
import io.adana.infinite.dtp.adapter.DtpAdapterRegistrar;
import io.adana.infinite.dtp.adapter.DubboAdapter;
import io.adana.infinite.dtp.adapter.RocketMqAdapter;
import io.adana.infinite.dtp.adapter.TomcatAdapter;
import io.adana.infinite.dtp.executor.DtpExecutor;
import io.adana.infinite.dtp.metrics.LoggingCollector;
import io.adana.infinite.dtp.metrics.MetricsCollector;
import io.adana.infinite.dtp.metrics.MetricsCollectorComposite;
import io.adana.infinite.dtp.metrics.MicrometerCollector;
import io.adana.infinite.dtp.monitor.AlarmManager;
import io.adana.infinite.dtp.monitor.DtpMonitor;
import io.adana.infinite.dtp.notifier.DingNotifier;
import io.adana.infinite.dtp.notifier.LarkNotifier;
import io.adana.infinite.dtp.notifier.Notifier;
import io.adana.infinite.dtp.notifier.NotifierFactory;
import io.adana.infinite.dtp.notifier.WechatNotifier;
import io.adana.infinite.dtp.notifier.WebhookNotifier;
import io.adana.infinite.dtp.registry.DtpRegistry;
import io.adana.infinite.dtp.refresher.EnvironmentRefresher;
import io.adana.infinite.dtp.refresher.NacosRefresher;
import io.adana.infinite.dtp.refresher.Refresher;
import io.adana.infinite.dtp.spring.DtpBeanPostProcessor;
import io.adana.infinite.dtp.support.DtpBannerPrinter;
import io.adana.infinite.dtp.support.DtpExecutorBuilder;
import io.adana.infinite.dtp.support.ExecutorWrapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.core.env.Environment;

import io.micrometer.core.instrument.MeterRegistry;

import java.util.ArrayList;
import java.util.List;

/**
 * 动态线程池 starter 自动装配入口。
 * <p>
 * 装配注册中心、Bean 后置处理器、刷新器（Nacos / Environment）。
 * 刷新器在容器启动后统一调用 {@link Refresher#start()} 注册配置监听。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12 14:55
 */
@Slf4j
@Configuration
@EnableConfigurationProperties(DtpProperties.class)
@ConditionalOnProperty(prefix = "dtp", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DtpAutoConfiguration {

    /**
     * 注册中心。
     *
     * @return DtpRegistry
     */
    @Bean
    @ConditionalOnMissingBean
    public DtpRegistry dtpRegistry() {
        return new DtpRegistry();
    }

    /**
     * 启动 Banner 打印器，容器刷新完成时输出 Infinite DTP 的 ASCII 图标、版本与仓库地址。
     * <p>
     * 通过 {@code dtp.enabled-banner=false} 关闭。
     * </p>
     *
     * @param dtpProperties 全局配置
     * @return Banner 打印监听器
     */
    @Bean
    public ApplicationListener<ContextRefreshedEvent> dtpBannerPrinter(DtpProperties dtpProperties) {
        DtpBannerPrinter printer = new DtpBannerPrinter(dtpProperties);
        return event -> printer.print();
    }

    /**
     * Bean 后置处理器，自动纳管容器中的线程池 Bean。
     *
     * @return DtpBeanPostProcessor
     */
    @Bean
    public DtpBeanPostProcessor dtpBeanPostProcessor() {
        return new DtpBeanPostProcessor();
    }

    /**
     * 自动创建注册器：容器就绪后遍历 {@code dtp.executors[*]}，
     * 对 {@code autoCreate=true} 的配置项调用 {@link DtpExecutorBuilder} 创建线程池并注册到 {@link DtpRegistry}。
     * <p>
     * 消费 DtpExecutorProps 的 executorType / queueType / rejectedHandlerType 等全部配置项，
     * 使 {@code dtp.executors[*]} 配置即可直接使用，无需手动 @Bean。
     * </p>
     *
     * @param dtpProperties 全局配置
     * @return DtpAutoExecutorRegistrar
     */
    @Bean
    public DtpAutoExecutorRegistrar dtpAutoExecutorRegistrar(DtpProperties dtpProperties) {
        return new DtpAutoExecutorRegistrar(dtpProperties);
    }

    /**
     * 自动创建注册器，容器就绪时按配置创建并注册线程池。
     */
    @Slf4j
    public static class DtpAutoExecutorRegistrar {

        private final DtpProperties dtpProperties;

        public DtpAutoExecutorRegistrar(DtpProperties dtpProperties) {
            this.dtpProperties = dtpProperties;
        }

        @PostConstruct
        public void register() {
            if (dtpProperties == null || dtpProperties.getExecutors() == null
                    || dtpProperties.getExecutors().isEmpty()) {
                return;
            }
            for (DtpExecutorProps props : dtpProperties.getExecutors()) {
                if (!props.isAutoCreate()) {
                    continue;
                }
                if (props.getThreadPoolName() == null || props.getThreadPoolName().isEmpty()) {
                    log.warn("DtpAutoExecutorRegistrar skip, threadPoolName is empty: {}", props);
                    continue;
                }
                if (DtpRegistry.getAllExecutorNames().contains(props.getThreadPoolName())) {
                    // 已由 DtpBeanPostProcessor 纳管的同名线程池，跳过避免覆盖
                    continue;
                }
                try {
                    DtpExecutor executor = DtpExecutorBuilder.build(props);
                    ExecutorWrapper wrapper = new ExecutorWrapper(executor);
                    DtpRegistry.registerExecutor(wrapper, "autoCreate");
                } catch (Exception e) {
                    log.error("DtpAutoExecutorRegistrar build failed, tpName: {}", props.getThreadPoolName(), e);
                }
            }
        }
    }

    /**
     * Nacos 刷新器，仅在 classpath 存在 NacosConfigManager 时装配。
     *
     * @param dtpProperties       全局配置
     * @param environment         环境
     * @param nacosConfigManager  Nacos 配置管理器（可能不存在）
     * @return NacosRefresher
     */
    @Bean
    @ConditionalOnClass(name = "com.alibaba.cloud.nacos.NacosConfigManager")
    @ConditionalOnMissingBean(NacosRefresher.class)
    public NacosRefresher nacosRefresher(DtpProperties dtpProperties,
                                         Environment environment,
                                         ObjectProvider<com.alibaba.cloud.nacos.NacosConfigManager> nacosConfigManager) {
        return new NacosRefresher(dtpProperties, environment, nacosConfigManager.getIfAvailable());
    }

    /**
     * Environment 刷新器，仅在 classpath 存在 spring-cloud-context 时装配。
     *
     * @param dtpProperties 全局配置
     * @param environment   环境
     * @return EnvironmentRefresher
     */
    @Bean
    @ConditionalOnClass(name = "org.springframework.cloud.context.environment.EnvironmentChangeEvent")
    @ConditionalOnMissingBean(EnvironmentRefresher.class)
    public EnvironmentRefresher environmentRefresher(DtpProperties dtpProperties, Environment environment) {
        return new EnvironmentRefresher(dtpProperties, environment);
    }

    /**
     * 启动所有刷新器：容器就绪后统一调用 start() 注册配置监听。
     *
     * @param refreshers 所有刷新器（可能为空）
     * @return 启动回调
     */
    @Bean
    public DtpRefresherStarter dtpRefresherStarter(List<Refresher> refreshers) {
        return new DtpRefresherStarter(refreshers);
    }

    /**
     * 刷新器启动器，容器就绪后触发所有刷新器的 start()。
     */
    @Slf4j
    public static class DtpRefresherStarter {

        private final List<Refresher> refreshers;

        public DtpRefresherStarter(List<Refresher> refreshers) {
            this.refreshers = refreshers != null ? refreshers : new ArrayList<>();
        }

        @PostConstruct
        public void start() {
            for (Refresher refresher : refreshers) {
                try {
                    refresher.start();
                } catch (Exception e) {
                    log.error("DtpRefresher [{}] start failed", refresher.name(), e);
                }
            }
        }
    }

    // ==================== 监控告警 ====================

    /**
     * 钉钉通知器。
     *
     * @return DingNotifier
     */
    @Bean
    @ConditionalOnMissingBean(DingNotifier.class)
    public DingNotifier dingNotifier() {
        return new DingNotifier();
    }

    /**
     * 企业微信通知器。
     *
     * @return WechatNotifier
     */
    @Bean
    @ConditionalOnMissingBean(WechatNotifier.class)
    public WechatNotifier wechatNotifier() {
        return new WechatNotifier();
    }

    /**
     * 飞书通知器。
     *
     * @return LarkNotifier
     */
    @Bean
    @ConditionalOnMissingBean(LarkNotifier.class)
    public LarkNotifier larkNotifier() {
        return new LarkNotifier();
    }

    /**
     * 通用 Webhook 通知器。
     *
     * @return WebhookNotifier
     */
    @Bean
    @ConditionalOnMissingBean(WebhookNotifier.class)
    public WebhookNotifier webhookNotifier() {
        return new WebhookNotifier();
    }

    /**
     * 通知器工厂，按平台标识分发。
     *
     * @param notifiers 所有已注册的通知器
     * @return NotifierFactory
     */
    @Bean
    public NotifierFactory notifierFactory(List<Notifier> notifiers) {
        return new NotifierFactory(notifiers);
    }

    /**
     * 告警管理器，检查阈值并触发通知。
     *
     * @param dtpProperties   全局配置
     * @param notifierFactory 通知器工厂
     * @return AlarmManager
     */
    @Bean
    public AlarmManager alarmManager(DtpProperties dtpProperties, NotifierFactory notifierFactory) {
        return new AlarmManager(dtpProperties, notifierFactory);
    }

    /**
     * 监控器，定时采集指标并触发告警检查，容器启动后开始、关闭时停止。
     *
     * @param dtpProperties    全局配置
     * @param alarmManager     告警管理器
     * @param metricsCollector 指标采集器
     * @return DtpMonitor
     */
    @Bean
    public DtpMonitor dtpMonitor(DtpProperties dtpProperties, AlarmManager alarmManager,
                                 MetricsCollector metricsCollector) {
        return new DtpMonitor(dtpProperties, alarmManager, metricsCollector);
    }

    /**
     * 监控器生命周期管理：启动调度与关闭清理。
     *
     * @param dtpMonitor 监控器
     * @return 生命周期管理器
     */
    @Bean
    public DtpMonitorLifecycle dtpMonitorLifecycle(DtpMonitor dtpMonitor) {
        return new DtpMonitorLifecycle(dtpMonitor);
    }

    /**
     * 监控器生命周期管理：启动调度与关闭清理。
     */
    @Slf4j
    public static class DtpMonitorLifecycle {

        private final DtpMonitor dtpMonitor;

        public DtpMonitorLifecycle(DtpMonitor dtpMonitor) {
            this.dtpMonitor = dtpMonitor;
        }

        @PostConstruct
        public void start() {
            dtpMonitor.start();
        }

        @PreDestroy
        public void stop() {
            dtpMonitor.stop();
        }
    }

    // ==================== 指标采集 ====================

    /**
     * Micrometer 采集器，仅在 classpath 存在 MeterRegistry 时装配。
     *
     * @param meterRegistry MeterRegistry（actuator 引入）
     * @return MicrometerCollector
     */
    @Bean
    @ConditionalOnClass(name = "io.micrometer.core.instrument.MeterRegistry")
    @ConditionalOnMissingBean(MicrometerCollector.class)
    public MicrometerCollector micrometerCollector(ObjectProvider<MeterRegistry> meterRegistry) {
        return new MicrometerCollector(meterRegistry.getIfAvailable());
    }

    /**
     * 日志采集器，始终装配。
     *
     * @return LoggingCollector
     */
    @Bean
    @ConditionalOnMissingBean(LoggingCollector.class)
    public LoggingCollector loggingCollector() {
        return new LoggingCollector();
    }

    /**
     * 组合采集器，按 {@code dtp.collector-types} 配置聚合多个采集器；
     * 未配置时默认使用全部已注册的采集器。
     *
     * @param dtpProperties  全局配置
     * @param collectors     所有已注册的采集器
     * @return 组合采集器
     */
    @Bean
    @Primary
    @ConditionalOnMissingBean(MetricsCollectorComposite.class)
    public MetricsCollectorComposite metricsCollectorComposite(DtpProperties dtpProperties,
                                                               List<MetricsCollector> collectors) {
        List<String> types = dtpProperties.getCollectorTypes();
        List<MetricsCollector> selected;
        if (types == null || types.isEmpty()) {
            // 未配置则使用全部
            selected = collectors;
        } else {
            selected = new ArrayList<>();
            for (MetricsCollector c : collectors) {
                if (types.contains(c.type())) {
                    selected.add(c);
                }
            }
        }
        return new MetricsCollectorComposite(selected);
    }

    // ==================== 三方中间件纳管 ====================

    /**
     * Tomcat 适配器，监听 WebServer 初始化事件纳管 Tomcat 内部线程池。
     *
     * @return TomcatAdapter
     */
    @Bean
    @ConditionalOnClass(name = "org.apache.catalina.core.StandardThreadExecutor")
    @ConditionalOnMissingBean(TomcatAdapter.class)
    public TomcatAdapter tomcatAdapter() {
        return new TomcatAdapter();
    }

    /**
     * Dubbo 适配器，反射获取 Dubbo 内部线程池。
     *
     * @return DubboAdapter
     */
    @Bean
    @ConditionalOnClass(name = "org.apache.dubbo.rpc.protocol.dubbo.DubboProtocol")
    @ConditionalOnMissingBean(DubboAdapter.class)
    public DubboAdapter dubboAdapter() {
        return new DubboAdapter();
    }

    /**
     * RocketMQ 适配器，从容器获取消费者实例绑定线程池。
     *
     * @return RocketMqAdapter
     */
    @Bean
    @ConditionalOnClass(name = "org.apache.rocketmq.client.consumer.DefaultMQPushConsumer")
    @ConditionalOnMissingBean(RocketMqAdapter.class)
    public RocketMqAdapter rocketMqAdapter() {
        return new RocketMqAdapter();
    }

    /**
     * 适配器注册器，容器就绪后纳管三方线程池到 DtpRegistry。
     *
     * @param adapters          所有适配器
     * @param dtpProperties     全局配置
     * @param applicationContext Spring 上下文
     * @return DtpAdapterRegistrar
     */
    @Bean
    public DtpAdapterRegistrar dtpAdapterRegistrar(List<DtpAdapter> adapters,
                                                   DtpProperties dtpProperties,
                                                   ApplicationContext applicationContext) {
        return new DtpAdapterRegistrar(adapters, dtpProperties, applicationContext);
    }
}
