package io.adana.infinite.framework.cache.common.config.provider;

import io.adana.infinite.framework.cache.common.config.domain.GlobalCacheConfig;
import io.adana.infinite.framework.cache.common.config.lifecycle.Lifecycle;
import io.adana.infinite.framework.cache.common.config.parser.DefaultSpringEncoderParser;
import io.adana.infinite.framework.cache.common.config.parser.DefaultSpringKeyConvertorParser;
import io.adana.infinite.framework.cache.common.core.function.EncoderParser;
import io.adana.infinite.framework.cache.common.core.manager.CacheManager;
import io.adana.infinite.framework.cache.common.core.metric.StatInfo;
import io.adana.infinite.framework.cache.common.core.context.CacheContext;
import io.adana.infinite.framework.cache.common.core.factory.context.SpringCacheContextFactory;
import io.adana.infinite.framework.cache.common.core.generate.CacheNameGenerator;
import io.adana.infinite.framework.cache.common.core.support.parser.KeyConvertorParser;
import io.adana.infinite.framework.cache.common.core.resolver.DefaultCacheResolver;
import io.adana.infinite.framework.cache.common.core.template.CacheBuilderTemplate;
import lombok.Getter;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.annotation.Configuration;

import java.util.function.Consumer;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-13 17:34
 * @version: 1.0
 */
@Configuration
public class SpringConfigProvider<K, V> implements ApplicationContextAware, Lifecycle {

    @Getter
    private final ConfigProvider<K, V> delegate;
    private ApplicationContext applicationContext;

    public SpringConfigProvider() {
        this.delegate = new ConfigProvider<>();
        delegate.setEncoderParser(new DefaultSpringEncoderParser());
        delegate.setKeyConvertorParser(new DefaultSpringKeyConvertorParser());
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }

    @Override
    public void init() {
        // 让解析器感知Spring上下文
        if (delegate.encoderParser instanceof ApplicationContextAware) {
            ((ApplicationContextAware) delegate.encoderParser).setApplicationContext(applicationContext);
        }
        if (delegate.keyConvertorParser instanceof ApplicationContextAware) {
            ((ApplicationContextAware) delegate.keyConvertorParser).setApplicationContext(applicationContext);
        }
        delegate.init();
    }

    @Override
    public void shutdown() {
        delegate.shutdown();
    }

    @Override
    public boolean isInitialized() {
        return delegate.isInitialized();
    }

    @Override
    public boolean isShutdown() {
        return delegate.isShutdown();
    }

    @Autowired(required = false)
    public void setEncoderParser(EncoderParser encoderParser) {
        delegate.setEncoderParser(encoderParser);
    }

    @Autowired(required = false)
    public void setKeyConvertorParser(KeyConvertorParser keyConvertorParser) {
        delegate.setKeyConvertorParser(keyConvertorParser);
    }

    @Autowired(required = false)
    public void setMetricsCallback(Consumer<StatInfo> metricsCallback) {
        delegate.setMetricsCallback(metricsCallback);
    }

    public GlobalCacheConfig<?> getGlobalCacheConfig() {
        return delegate.getGlobalCacheConfig();
    }

    public void setGlobalCacheConfig(GlobalCacheConfig<?> globalCacheConfig) {
        delegate.setGlobalCacheConfig(globalCacheConfig);
    }


    public CacheBuilderTemplate<K, V> getCacheBuilderTemplate() {
        return delegate.getCacheBuilderTemplate();
    }

    public CacheContext<K, V> newContext(CacheManager<K, V> cacheManager) {
        return new CacheContext<>(new DefaultCacheResolver<>(cacheManager, delegate),
                new SpringCacheContextFactory<>(applicationContext));
    }

    public CacheNameGenerator createCacheNameGenerator(String[] hiddenPackages) {
        return delegate.createCacheNameGenerator(hiddenPackages);
    }
}
