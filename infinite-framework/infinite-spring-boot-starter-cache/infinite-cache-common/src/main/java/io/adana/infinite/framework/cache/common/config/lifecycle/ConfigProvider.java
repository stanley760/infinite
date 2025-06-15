package io.adana.infinite.framework.cache.common.config.lifecycle;

import io.adana.infinite.framework.cache.common.config.domain.GlobalCacheConfig;
import io.adana.infinite.framework.cache.common.core.builder.CacheBuilder;
import io.adana.infinite.framework.cache.common.core.builder.EmbeddedCacheBuilder;
import io.adana.infinite.framework.cache.common.core.builder.ExternalCacheBuilder;
import io.adana.infinite.framework.cache.common.core.cache.embedded.EmbeddedCacheConfig;
import io.adana.infinite.framework.cache.common.core.cache.external.ExternalCacheConfig;
import io.adana.infinite.framework.cache.common.core.cache.support.parser.DefaultEncoderParser;
import io.adana.infinite.framework.cache.common.core.cache.support.parser.DefaultKeyConvertorParser;
import io.adana.infinite.framework.cache.common.core.cache.support.parser.KeyConvertorParser;
import io.adana.infinite.framework.cache.common.core.function.EncoderParser;
import io.adana.infinite.framework.cache.common.core.function.ParserFunction;
import io.adana.infinite.framework.cache.common.core.metric.StatInfo;
import io.adana.infinite.framework.cache.common.core.template.CacheBuilderTemplate;
import io.adana.infinite.framework.cache.common.core.template.CacheMonitorInstaller;
import io.adana.infinite.framework.cache.common.core.template.MetricsMonitorInstaller;
import io.adana.infinite.framework.cache.common.core.template.NotifyMonitorInstaller;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * @author ywb
 * @description:
 * @datetime 2025-06-13 17:34
 * @version: 1.0
 */
@Slf4j
public class ConfigProvider<K, V> implements Lifecycle {

    protected GlobalCacheConfig<?> globalCacheConfig;

    protected EncoderParser encoderParser;

    protected KeyConvertorParser keyConvertorParser;

    private Consumer<StatInfo> metricsCallback;

    private CacheBuilderTemplate<K, V> cacheBuilderTemplate;

    private boolean initialized = false;

    private boolean shutdown = false;

    public ConfigProvider() {
        encoderParser = new DefaultEncoderParser();
        keyConvertorParser = new DefaultKeyConvertorParser();
        // metricsCallback = new StatInfoLogger(false);
    }

    @Override
    public void init() {
        if (initialized) return;

        Map<String, ? extends CacheBuilder<?>> localCacheBuilders = globalCacheConfig.getLocalCacheBuilders();
        Map<String, ? extends CacheBuilder<?>> remoteCacheBuilders = globalCacheConfig.getRemoteCacheBuilders();
        cacheBuilderTemplate = new CacheBuilderTemplate<>(globalCacheConfig.isPenetrationProtect(),
                localCacheBuilders, remoteCacheBuilders);
        for (CacheBuilder<?> builder : globalCacheConfig.getLocalCacheBuilders().values()) {
            EmbeddedCacheBuilder eb = (EmbeddedCacheBuilder) builder;
            EmbeddedCacheConfig<Object, Object> config = eb.getConfig();
            if (config.getKeyConvertor() instanceof ParserFunction<Object> f) {
                eb.setKeyConvertor(parseKeyConvertor(f.value()));
            }
        }
        for (CacheBuilder<?> builder : globalCacheConfig.getRemoteCacheBuilders().values()) {
            ExternalCacheBuilder eb = (ExternalCacheBuilder) builder;
            ExternalCacheConfig<Object, Object> config = eb.getConfig();
            Function<Object, Object> keyConvertor = config.getKeyConvertor();
            Function<Object, byte[]> valueEncoder = config.getValueEncoder();
            if (keyConvertor instanceof ParserFunction<Object> f) {
                eb.setKeyConvertor(parseKeyConvertor(f.value()));
            }
            if (valueEncoder instanceof ParserFunction f) {
                eb.setValueEncoder(parseValueEncoder(f.value()));
            }
            if (valueEncoder instanceof ParserFunction f) {
                eb.setValueDecoder(parseValueDecoder(f.value()));
            }
        }
        initCacheMonitorInstallers();
        initialized = true;
        shutdown = false;
    }

    protected void initCacheMonitorInstallers() {
        cacheBuilderTemplate.getCacheMonitorInstallers().add(metricsMonitorInstaller());
        cacheBuilderTemplate.getCacheMonitorInstallers().add(notifyMonitorInstaller());
        for (CacheMonitorInstaller i : cacheBuilderTemplate.getCacheMonitorInstallers()) {
            if (i instanceof Lifecycle) {
                ((Lifecycle) i).init();
            }
        }
    }

    protected CacheMonitorInstaller metricsMonitorInstaller() {
        Duration interval = null;
        if (globalCacheConfig.getStatIntervalMinutes() > 0) {
            interval = Duration.ofMinutes(globalCacheConfig.getStatIntervalMinutes());
        }
        MetricsMonitorInstaller i = new MetricsMonitorInstaller(metricsCallback, interval);
        i.init();
        return i;
    }

    protected CacheMonitorInstaller notifyMonitorInstaller() {
        return new NotifyMonitorInstaller(area -> globalCacheConfig.getRemoteCacheBuilders().get(area));
    }

    public CacheBuilderTemplate getCacheBuilderTemplate() {
        return cacheBuilderTemplate;
    }

    @Override
    public void shutdown() {
        if (!initialized || shutdown) return;
        try {
            for (CacheMonitorInstaller i : cacheBuilderTemplate.getCacheMonitorInstallers()) {
                if (i instanceof Lifecycle) {
                    ((Lifecycle) i).shutdown();
                }
            }
        } catch (Exception e) {
            log.error("close fail", e);
        }
        shutdown = true;
        initialized = false;
    }

    public Function<Object, byte[]> parseValueEncoder(String valueEncoder) {
        return encoderParser.parseEncoder(valueEncoder);
    }

    public Function<byte[], Object> parseValueDecoder(String valueDecoder) {
        return encoderParser.parseDecoder(valueDecoder);
    }

    public Function<Object, Object> parseKeyConvertor(String convertor) {
        return keyConvertorParser.parseKeyConvertor(convertor);
    }

    public CacheNameGenerator createCacheNameGenerator(String[] hiddenPackages) {
        return new DefaultCacheNameGenerator(hiddenPackages);
    }

    public CacheContext newContext(CacheManager cacheManager) {
        return new CacheContext(cacheManager, this, globalCacheConfig);
    }

    public void setEncoderParser(EncoderParser encoderParser) {
        this.encoderParser = encoderParser;
    }

    public void setKeyConvertorParser(KeyConvertorParser keyConvertorParser) {
        this.keyConvertorParser = keyConvertorParser;
    }

    public GlobalCacheConfig getGlobalCacheConfig() {
        return globalCacheConfig;
    }

    public void setGlobalCacheConfig(GlobalCacheConfig globalCacheConfig) {
        this.globalCacheConfig = globalCacheConfig;
    }

    public void setMetricsCallback(Consumer<StatInfo> metricsCallback) {
        this.metricsCallback = metricsCallback;
    }

    public boolean isInitialized() {
        return initialized;
    }

    public boolean isShutdown() {
        return shutdown;
    }
}
