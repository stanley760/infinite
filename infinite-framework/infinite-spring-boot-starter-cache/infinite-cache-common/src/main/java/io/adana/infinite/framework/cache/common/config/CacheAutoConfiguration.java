package io.adana.infinite.framework.cache.common.config;

import io.adana.infinite.framework.cache.common.config.caffeine.CaffeineAutoConfiguration;
import io.adana.infinite.framework.cache.common.config.domain.CacheProperties;
import io.adana.infinite.framework.cache.common.config.domain.GlobalCacheConfig;
import io.adana.infinite.framework.cache.common.config.init.AutoConfigureBeans;
import io.adana.infinite.framework.cache.common.config.lifecycle.SpringConfigProvider;
import io.adana.infinite.framework.cache.common.config.linkhashmap.LinkedHashMapAutoConfiguration;
import io.adana.infinite.framework.cache.common.core.builder.CacheBuilder;
import io.adana.infinite.framework.cache.common.core.manager.SimpleCacheManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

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

    @Bean
    public static BeanDependencyManager beanDependencyManager() {
        return new BeanDependencyManager();
    }

    @Bean(name = "cacheManager", destroyMethod = "close")
    @ConditionalOnMissingBean
    public SimpleCacheManager cacheManager(@Autowired SpringConfigProvider springConfigProvider) {
        return new SimpleCacheManager(springConfigProvider.getCacheBuilderTemplate());
    }

    @Bean
    @ConditionalOnMissingBean
    public AutoConfigureBeans<T> autoConfigureBeans() {
        return new AutoConfigureBeans<>();
    }

    @Bean(name = "globalCacheConfig")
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
