package io.adana.infinite.dtp.config;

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
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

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
     * 注册中心，注入 DtpProperties 供刷新逻辑使用。
     *
     * @param dtpProperties 全局配置
     * @return DtpRegistry
     */
    @Bean
    @ConditionalOnMissingBean
    public DtpRegistry dtpRegistry(DtpProperties dtpProperties) {
        return new DtpRegistry(dtpProperties);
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
     * @param dtpProperties 全局配置
     * @param alarmManager  告警管理器
     * @return DtpMonitor
     */
    @Bean
    public DtpMonitor dtpMonitor(DtpProperties dtpProperties, AlarmManager alarmManager) {
        return new DtpMonitor(dtpProperties, alarmManager);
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
}
