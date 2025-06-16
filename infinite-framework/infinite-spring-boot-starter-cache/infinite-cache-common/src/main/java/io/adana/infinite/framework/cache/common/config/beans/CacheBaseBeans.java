package io.adana.infinite.framework.cache.common.config.beans;

import io.adana.infinite.framework.cache.common.config.domain.GlobalCacheConfig;
import io.adana.infinite.framework.cache.common.config.lifecycle.ConfigProvider;
import io.adana.infinite.framework.cache.common.config.lifecycle.SpringConfigProvider;
import io.adana.infinite.framework.cache.common.core.cache.support.parser.KeyConvertorParser;
import io.adana.infinite.framework.cache.common.core.function.EncoderParser;
import io.adana.infinite.framework.cache.common.core.manager.SimpleCacheManager;
import io.adana.infinite.framework.cache.common.core.metric.StatInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;

import java.util.function.Consumer;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-16 15:28
 * @version: 1.0
 */
public class CacheBaseBeans<K, V> {
    protected SpringConfigProvider<K, V> createConfigProvider() {
        return new SpringConfigProvider<>();
    }

    @Bean(destroyMethod = "shutdown")
    public SpringConfigProvider<K, V> springConfigProvider(
            @Autowired ApplicationContext applicationContext,
            @Autowired GlobalCacheConfig<?> globalCacheConfig,
            @Autowired(required = false) EncoderParser encoderParser,
            @Autowired(required = false) KeyConvertorParser keyConvertorParser,
            @Autowired(required = false) Consumer<StatInfo> metricsCallback) {
        SpringConfigProvider<K, V> cp = createConfigProvider();
        cp.setApplicationContext(applicationContext);
        cp.setGlobalCacheConfig(globalCacheConfig);

        if (encoderParser != null) {
            cp.setEncoderParser(encoderParser);
        }

        if (keyConvertorParser != null) {
            cp.setKeyConvertorParser(keyConvertorParser);
        }

        if (metricsCallback != null) {
            cp.setMetricsCallback(metricsCallback);
        }
        cp.init();
        return cp;
    }

    @Bean(name = "cacheManager",destroyMethod = "close")
    public SimpleCacheManager<K, V> cacheManager(@Autowired ConfigProvider<K, V> configProvider) {
        return new SimpleCacheManager<>(configProvider.getCacheBuilderTemplate());
    }
}
