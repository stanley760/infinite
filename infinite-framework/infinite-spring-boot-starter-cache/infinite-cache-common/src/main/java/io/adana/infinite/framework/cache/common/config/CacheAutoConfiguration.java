package io.adana.infinite.framework.cache.common.config;

import io.adana.infinite.framework.cache.common.config.beans.BeanDependencyManager;
import io.adana.infinite.framework.cache.common.config.beans.CacheBaseBeans;
import io.adana.infinite.framework.cache.common.config.caffeine.CaffeineAutoConfiguration;
import io.adana.infinite.framework.cache.common.config.domain.CacheProperties;
import io.adana.infinite.framework.cache.common.config.domain.GlobalCacheConfig;
import io.adana.infinite.framework.cache.common.config.init.AutoConfigureBeans;
import io.adana.infinite.framework.cache.common.config.lifecycle.SpringConfigProvider;
import io.adana.infinite.framework.cache.common.config.linkhashmap.LinkedHashMapAutoConfiguration;
import io.adana.infinite.framework.cache.common.core.builder.CacheBuilder;
import io.adana.infinite.framework.cache.common.core.cache.support.parser.KeyConvertorParser;
import io.adana.infinite.framework.cache.common.core.function.EncoderParser;
import io.adana.infinite.framework.cache.common.core.manager.SimpleCacheManager;
import io.adana.infinite.framework.cache.common.core.metric.StatInfo;
import io.adana.infinite.framework.cache.common.core.template.CacheBuilderTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import java.util.function.Consumer;

/**
 * @author ywb
 * @description:
 * @datetime 2025-06-13 16:13
 * @version: 1.0
 */
@AutoConfiguration
@ConditionalOnClass(GlobalCacheConfig.class)
@ConditionalOnMissingBean(GlobalCacheConfig.class)
@EnableConfigurationProperties(CacheProperties.class)
@Import({
        CaffeineAutoConfiguration.class,
        LinkedHashMapAutoConfiguration.class
})
public class CacheAutoConfiguration<T extends CacheBuilder<T>> {

    public static final String GLOBAL_CACHE_CONFIG_NAME = "globalCacheConfig";

    @Bean
    public static BeanDependencyManager beanDependencyManager() {
        return new BeanDependencyManager();
    }

    @Bean(destroyMethod = "shutdown")
    @ConditionalOnMissingBean
    public <K, V> SpringConfigProvider<K, V> springConfigProvider(
            @Autowired ApplicationContext applicationContext,
            @Autowired GlobalCacheConfig<T> globalCacheConfig,
            @Autowired(required = false) EncoderParser encoderParser,
            @Autowired(required = false) KeyConvertorParser keyConvertorParser,
            @Autowired(required = false) Consumer<StatInfo> metricsCallback) {
        return new CacheBaseBeans<K, V>().springConfigProvider(applicationContext, globalCacheConfig,
                encoderParser, keyConvertorParser, metricsCallback);
    }

    @Bean(name = "cacheManager", destroyMethod = "close")
    @ConditionalOnMissingBean
    public <K, V> SimpleCacheManager<K, V> cacheManager(@Autowired SpringConfigProvider<K, V> springConfigProvider) {
        CacheBuilderTemplate<K, V> template = springConfigProvider.getCacheBuilderTemplate();
        return new SimpleCacheManager<>(template);
    }

    @Bean
    @ConditionalOnMissingBean
    public AutoConfigureBeans<T> autoConfigureBeans() {
        return new AutoConfigureBeans<>();
    }

    @Bean(name = GLOBAL_CACHE_CONFIG_NAME)
    public GlobalCacheConfig<T> globalCacheConfig(AutoConfigureBeans<T> autoConfigureBeans, CacheProperties props) {
        GlobalCacheConfig<T> globalCacheConfig = new GlobalCacheConfig<>();
        globalCacheConfig.setHiddenPackages(props.getHiddenPackages());
        globalCacheConfig.setStatIntervalMinutes(props.getStatIntervalMinutes());
        globalCacheConfig.setPenetrationProtect(props.isPenetrationProtect());
        globalCacheConfig.setEnableMethodCache(props.isEnableMethodCache());
        globalCacheConfig.setLocalCacheBuilders(autoConfigureBeans.getLocalCacheBuilders());
        globalCacheConfig.setRemoteCacheBuilders(autoConfigureBeans.getRemoteCacheBuilders());
        return globalCacheConfig;
    }
}
