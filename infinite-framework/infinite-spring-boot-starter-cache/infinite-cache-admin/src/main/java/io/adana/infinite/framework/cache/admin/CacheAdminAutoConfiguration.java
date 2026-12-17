package io.adana.infinite.framework.cache.admin;

import io.adana.infinite.framework.cache.admin.browser.LocalCacheKeyBrowser;
import io.adana.infinite.framework.cache.admin.report.CacheAdminTransport;
import io.adana.infinite.framework.cache.admin.report.CacheInstanceRegistrar;
import io.adana.infinite.framework.cache.admin.report.CacheStatReporter;
import io.adana.infinite.framework.cache.admin.report.DubboCacheAdminTransport;
import io.adana.infinite.framework.cache.admin.report.NoopCacheAdminTransport;
import io.adana.infinite.framework.cache.admin.rpc.DubboNodeExporter;
import io.adana.infinite.framework.cache.admin.service.CacheNodeAdminService;
import io.adana.infinite.framework.cache.admin.support.CacheInstanceIdentity;
import io.adana.infinite.framework.cache.config.ConfigMap;
import io.adana.infinite.framework.cache.core.browser.CacheKeyBrowser;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.jedis.browser.JedisCacheKeyBrowser;
import io.adana.infinite.framework.cache.lettuce.browser.LettuceCacheKeyBrowser;
import io.adana.infinite.framework.cache.redisson.browser.RedissonCacheKeyBrowser;
import io.adana.infinite.framework.cache.springdata.browser.SpringDataCacheKeyBrowser;
import io.adana.infinite.framework.cache.support.GlobalCacheConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

/**
 * 缓存管理端自动装配。
 *
 * <p>默认关闭（infinite.cache.admin.enabled=false），关闭时不注册任何 Bean、不产生任何额外线程与 RPC。
 *
 * @author stanley
 */
@Slf4j
@AutoConfiguration
@ConditionalOnClass(GlobalCacheConfig.class)
@ConditionalOnProperty(prefix = "infinite.cache.admin", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(CacheAdminProperties.class)
@SuppressWarnings({"rawtypes", "unchecked"})
public class CacheAdminAutoConfiguration {

    /**
     * admin 开启且未配置统计间隔时补默认 1 分钟——否则 MetricsMonitorInstaller 不启动，页面无数据。 用 BeanPostProcessor 保证在
     * springConfigProvider 消费 GlobalCacheConfig 之前生效。
     */
    @Bean
    public static BeanPostProcessor cacheAdminStatIntervalProcessor(Environment env) {
        boolean enabled =
                Boolean.parseBoolean(env.getProperty("infinite.cache.admin.enabled", "false"));
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName)
                    throws BeansException {
                if (enabled
                        && bean instanceof GlobalCacheConfig gcc
                        && gcc.getStatIntervalMinutes() <= 0) {
                    gcc.setStatIntervalMinutes(1);
                    log.info(
                            "[cache-admin] statIntervalMinutes not configured, default to 1 minute");
                }
                return bean;
            }
        };
    }

    @Bean
    @ConditionalOnMissingBean
    public CacheInstanceIdentity cacheInstanceIdentity(Environment env) {
        return CacheInstanceIdentity.from(env);
    }

    @Bean
    @ConditionalOnMissingBean
    public io.adana.infinite.framework.cache.admin.config.CacheConfigOverrideApplier
            cacheConfigOverrideApplier(
                    CacheManager cacheManager, ObjectProvider<ConfigMap> configMapProvider) {
        return new io.adana.infinite.framework.cache.admin.config.CacheConfigOverrideApplier(
                cacheManager, configMapProvider.getIfAvailable());
    }

    @Bean
    @ConditionalOnMissingBean
    public CacheNodeAdminService cacheNodeAdminService(
            CacheManager cacheManager,
            ObjectProvider<ConfigMap> configMapProvider,
            ObjectProvider<CacheKeyBrowser> browsers,
            io.adana.infinite.framework.cache.admin.config.CacheConfigOverrideApplier
                    overrideApplier,
            ObjectProvider<
                            io.adana.infinite.framework.cache.admin.governance
                                    .CacheGovernancePolicyHolder>
                    governanceHolderProvider) {
        return new CacheNodeAdminService(
                cacheManager,
                configMapProvider.getIfAvailable(),
                browsers.stream().toList(),
                overrideApplier,
                governanceHolderProvider.getIfAvailable());
    }

    // ---------- 治理（P3）：默认关闭 ----------

    @Bean
    @ConditionalOnProperty(
            prefix = "infinite.cache.admin",
            name = "governance-enabled",
            havingValue = "true")
    public io.adana.infinite.framework.cache.admin.governance.CacheGovernancePolicyHolder
            cacheGovernancePolicyHolder(CacheManager cacheManager, CacheAdminProperties props) {
        return new io.adana.infinite.framework.cache.admin.governance.CacheGovernancePolicyHolder(
                props.isGovernanceEnabled(), cacheManager);
    }

    @Bean
    @ConditionalOnBean(
            io.adana.infinite.framework.cache.admin.governance.CacheGovernancePolicyHolder.class)
    public io.adana.infinite.framework.cache.admin.governance.CacheGovernanceHandleStrategy
            cacheGovernanceHandleStrategy(
                    io.adana.infinite.framework.cache.admin.governance.CacheGovernancePolicyHolder
                            holder) {
        return new io.adana.infinite.framework.cache.admin.governance.CacheGovernanceHandleStrategy(
                holder);
    }

    // ---------- key 浏览器：按 classpath 条件装配 ----------

    @Bean
    public LocalCacheKeyBrowser localCacheKeyBrowser() {
        return new LocalCacheKeyBrowser();
    }

    @Bean
    @ConditionalOnClass(name = "io.adana.infinite.framework.cache.jedis.cache.JedisCache")
    public JedisCacheKeyBrowser jedisCacheKeyBrowser() {
        return new JedisCacheKeyBrowser();
    }

    @Bean
    @ConditionalOnClass(name = "io.adana.infinite.framework.cache.lettuce.cache.LettuceRedisCache")
    public LettuceCacheKeyBrowser lettuceCacheKeyBrowser() {
        return new LettuceCacheKeyBrowser();
    }

    @Bean
    @ConditionalOnClass(name = "io.adana.infinite.framework.cache.redisson.cache.RedissonCache")
    public RedissonCacheKeyBrowser redissonCacheKeyBrowser() {
        return new RedissonCacheKeyBrowser();
    }

    @Bean
    @ConditionalOnClass(
            name = "io.adana.infinite.framework.cache.springdata.cache.RedisSpringDataCache")
    public SpringDataCacheKeyBrowser springDataCacheKeyBrowser() {
        return new SpringDataCacheKeyBrowser();
    }

    // ---------- 上报传输层 ----------

    @Bean
    @ConditionalOnClass(name = "org.apache.dubbo.config.annotation.DubboReference")
    public DubboCacheAdminTransport dubboCacheAdminTransport() {
        return new DubboCacheAdminTransport();
    }

    @Bean
    @ConditionalOnMissingBean(CacheAdminTransport.class)
    public NoopCacheAdminTransport noopCacheAdminTransport() {
        log.info("[cache-admin] Dubbo not present, stat reporting degraded to log-only");
        return new NoopCacheAdminTransport();
    }

    @Bean(initMethod = "start", destroyMethod = "stop")
    public CacheStatReporter cacheStatReporter(
            CacheAdminTransport transport,
            CacheInstanceIdentity identity,
            CacheAdminProperties props) {
        return new CacheStatReporter(transport, identity, props.getReportQueueCapacity());
    }

    @Bean
    public CacheInstanceRegistrar cacheInstanceRegistrar(
            CacheNodeAdminService nodeAdminService,
            CacheAdminTransport transport,
            CacheInstanceIdentity identity,
            io.adana.infinite.framework.cache.admin.config.CacheConfigOverrideApplier
                    overrideApplier,
            ObjectProvider<
                            io.adana.infinite.framework.cache.admin.governance
                                    .CacheGovernancePolicyHolder>
                    governanceHolderProvider,
            CacheManager cacheManager,
            ObjectProvider<ConfigMap> configMapProvider,
            CacheAdminProperties props) {
        return new CacheInstanceRegistrar(
                nodeAdminService,
                transport,
                identity,
                overrideApplier,
                governanceHolderProvider.getIfAvailable(),
                cacheManager,
                configMapProvider.getIfAvailable(),
                props.getHeartbeatSeconds());
    }

    // ---------- 节点查询导出 ----------

    @Bean
    @ConditionalOnClass(name = "org.apache.dubbo.config.ServiceConfig")
    public DubboNodeExporter dubboNodeExporter(
            CacheNodeAdminService nodeAdminService, CacheInstanceIdentity identity) {
        return new DubboNodeExporter(nodeAdminService, identity.getAppName());
    }
}
