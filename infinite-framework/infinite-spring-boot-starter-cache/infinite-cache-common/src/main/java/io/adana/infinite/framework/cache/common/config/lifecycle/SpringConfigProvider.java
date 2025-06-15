package io.adana.infinite.framework.cache.common.config.lifecycle;

import io.adana.infinite.framework.cache.common.config.domain.GlobalCacheConfig;
import io.adana.infinite.framework.cache.common.core.cache.support.parser.DefaultSpringEncoderParser;
import io.adana.infinite.framework.cache.common.core.cache.support.parser.DefaultSpringKeyConvertorParser;
import io.adana.infinite.framework.cache.common.core.cache.support.parser.KeyConvertorParser;
import io.adana.infinite.framework.cache.common.core.function.EncoderParser;
import io.adana.infinite.framework.cache.common.core.manager.CacheManager;
import io.adana.infinite.framework.cache.common.core.metric.StatInfo;
import io.adana.infinite.framework.cache.common.core.template.CacheBuilderTemplate;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;

import java.util.function.Consumer;

/**
 * @author stanley
 * @description: todo
 * @datetime 2025-06-13 17:34
 * @version: 1.0
 */
public class SpringConfigProvider implements ApplicationContextAware, Lifecycle {

    private final ConfigProvider delegate = new ConfigProvider<>();
    private ApplicationContext applicationContext;

    public SpringConfigProvider() {
        delegate.setEncoderParser(new DefaultSpringEncoderParser());
        delegate.setKeyConvertorParser(new DefaultSpringKeyConvertorParser());
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
        // 让解析器感知Spring上下文
        if (delegate.encoderParser instanceof ApplicationContextAware) {
            ((ApplicationContextAware) delegate.encoderParser).setApplicationContext(applicationContext);
        }
        if (delegate.keyConvertorParser instanceof ApplicationContextAware) {
            ((ApplicationContextAware) delegate.keyConvertorParser).setApplicationContext(applicationContext);
        }
    }

    @Override
    public void init() {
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

    public void setEncoderParser(EncoderParser encoderParser) {
        delegate.setEncoderParser(encoderParser);
    }

    public void setKeyConvertorParser(KeyConvertorParser keyConvertorParser) {
        delegate.setKeyConvertorParser(keyConvertorParser);
    }

    public void setMetricsCallback(Consumer<StatInfo> metricsCallback) {
        delegate.setMetricsCallback(metricsCallback);
    }

    public GlobalCacheConfig getGlobalCacheConfig() {
        return delegate.getGlobalCacheConfig();
    }

    public void setGlobalCacheConfig(GlobalCacheConfig globalCacheConfig) {
        delegate.setGlobalCacheConfig(globalCacheConfig);
    }


    public CacheBuilderTemplate getCacheBuilderTemplate() {
        return delegate.getCacheBuilderTemplate();
    }

    public CacheContext newContext(CacheManager cacheManager) {
        return new SpringCacheContext(cacheManager, this, getGlobalCacheConfig(), applicationContext);
    }
}
