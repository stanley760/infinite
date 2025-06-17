package io.adana.infinite.framework.cache.common.config.provider;

import io.adana.infinite.framework.cache.common.config.domain.GlobalCacheConfig;
import io.adana.infinite.framework.cache.common.config.lifecycle.Lifecycle;
import io.adana.infinite.framework.cache.common.config.lifecycle.LifecycleManager;
import io.adana.infinite.framework.cache.common.core.builder.CacheBuilder;
import io.adana.infinite.framework.cache.common.core.builder.EmbeddedCacheBuilder;
import io.adana.infinite.framework.cache.common.core.builder.ExternalCacheBuilder;
import io.adana.infinite.framework.cache.common.core.function.EncoderParser;
import io.adana.infinite.framework.cache.common.core.function.ParserFunction;
import io.adana.infinite.framework.cache.common.core.manager.CacheManager;
import io.adana.infinite.framework.cache.common.core.metric.StatInfo;
import io.adana.infinite.framework.cache.common.core.support.context.CacheContext;
import io.adana.infinite.framework.cache.common.core.support.embedded.EmbeddedCacheConfig;
import io.adana.infinite.framework.cache.common.core.support.external.ExternalCacheConfig;
import io.adana.infinite.framework.cache.common.core.support.generate.CacheNameGenerator;
import io.adana.infinite.framework.cache.common.core.support.generate.DefaultCacheNameGenerator;
import io.adana.infinite.framework.cache.common.core.support.parser.DefaultEncoderParser;
import io.adana.infinite.framework.cache.common.core.support.parser.DefaultKeyConvertorParser;
import io.adana.infinite.framework.cache.common.core.support.parser.KeyConvertorParser;
import io.adana.infinite.framework.cache.common.core.support.stat.StatInfoLogger;
import io.adana.infinite.framework.cache.common.core.template.CacheBuilderTemplate;
import io.adana.infinite.framework.cache.common.core.template.CacheMonitorInstaller;
import io.adana.infinite.framework.cache.common.core.template.MetricsMonitorInstaller;
import io.adana.infinite.framework.cache.common.core.template.NotifyMonitorInstaller;
import lombok.Getter;
import lombok.Setter;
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

    private final LifecycleManager lifecycleManager;

    @Getter
    @Setter
    protected GlobalCacheConfig<?> globalCacheConfig;

    @Setter
    protected EncoderParser encoderParser;

    @Setter
    protected KeyConvertorParser keyConvertorParser;

    @Setter
    private Consumer<StatInfo> metricsCallback;

    @Getter
    private CacheBuilderTemplate<K, V> cacheBuilderTemplate;

    public ConfigProvider() {
        this.lifecycleManager = new LifecycleManager(this::doInit, this::doShutdown);
        this.encoderParser = new DefaultEncoderParser();
        this.keyConvertorParser = new DefaultKeyConvertorParser();
        metricsCallback = new StatInfoLogger(false);
    }
    @Override
    public final void init() {
        lifecycleManager.init();
    }

    @Override
    public final void shutdown() {
        lifecycleManager.shutdown();
    }

    @Override
    public boolean isInitialized() {
        return lifecycleManager.isInitialized();
    }

    @Override
    public boolean isShutdown() {
        return lifecycleManager.isShutdown();
    }

    protected void doInit() {
        Map<String, ? extends CacheBuilder<?>> localCacheBuilders = globalCacheConfig.getLocalCacheBuilders();
        Map<String, ? extends CacheBuilder<?>> remoteCacheBuilders = globalCacheConfig.getRemoteCacheBuilders();
        cacheBuilderTemplate = new CacheBuilderTemplate<>(globalCacheConfig.isPenetrationProtect(),
                localCacheBuilders, remoteCacheBuilders);

        // 配置本地缓存构建器
        configureLocalCacheBuilders();
        // 配置远程缓存构建器
        configureRemoteCacheBuilders();
        // 初始化监控安装器
        initCacheMonitorInstallers();
    }

    protected void doShutdown() {
        try {
            for (CacheMonitorInstaller<K, V> installer : cacheBuilderTemplate.getCacheMonitorInstallers()) {
                if (installer instanceof Lifecycle) {
                    ((Lifecycle) installer).shutdown();
                }
            }
        } catch (Exception e) {
            log.error("close fail", e);
        }
    }

    private void configureLocalCacheBuilders() {
        for (CacheBuilder<?> builder : globalCacheConfig.getLocalCacheBuilders().values()) {
            EmbeddedCacheBuilder eb = (EmbeddedCacheBuilder) builder;
            EmbeddedCacheConfig<Object, Object> config = eb.getConfig();
            if (config.getKeyConvertor() instanceof ParserFunction<Object>(String value)) {
                eb.setKeyConvertor(parseKeyConvertor(value));
            }
        }
    }

    private void configureRemoteCacheBuilders() {
        for (CacheBuilder<?> builder : globalCacheConfig.getRemoteCacheBuilders().values()) {
            ExternalCacheBuilder<?> eb = (ExternalCacheBuilder<?>) builder;
            ExternalCacheConfig<Object, Object> config = eb.getConfig();
            Function<Object, Object> keyConvertor = config.getKeyConvertor();
            Function<Object, byte[]> valueEncoder = config.getValueEncoder();
            if (keyConvertor instanceof ParserFunction<Object>(String value)) {
                eb.setKeyConvertor(parseKeyConvertor(value));
            }
            if (valueEncoder instanceof ParserFunction f) {
                eb.setValueEncoder(parseValueEncoder(f.value()));
            }
            if (valueEncoder instanceof ParserFunction f) {
                eb.setValueDecoder(parseValueDecoder(f.value()));
            }
        }
    }

    protected void initCacheMonitorInstallers() {
        cacheBuilderTemplate.getCacheMonitorInstallers().add(metricsMonitorInstaller());
        cacheBuilderTemplate.getCacheMonitorInstallers().add(notifyMonitorInstaller());
        for (CacheMonitorInstaller<K, V> i : cacheBuilderTemplate.getCacheMonitorInstallers()) {
            if (i instanceof Lifecycle) {
                ((Lifecycle) i).init();
            }
        }
    }

    protected CacheMonitorInstaller<K, V> metricsMonitorInstaller() {
        Duration interval = null;
        if (globalCacheConfig.getStatIntervalMinutes() > 0) {
            interval = Duration.ofMinutes(globalCacheConfig.getStatIntervalMinutes());
        }
        MetricsMonitorInstaller<K, V> i = new MetricsMonitorInstaller<>(metricsCallback, interval);
        i.init();
        return i;
    }

    protected CacheMonitorInstaller<K, V> notifyMonitorInstaller() {
        return new NotifyMonitorInstaller<>(group -> globalCacheConfig.getRemoteCacheBuilders().get(group));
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

    // todo
    public CacheContext newContext(CacheManager<K, V> cacheManager) {
        return new CacheContext(cacheManager, this, globalCacheConfig);
    }

}
