package io.adana.infinite.framework.cache.common.config.provider;

import io.adana.infinite.framework.cache.common.config.domain.CacheProperties;
import io.adana.infinite.framework.cache.common.config.domain.GlobalCacheConfig;
import io.adana.infinite.framework.cache.common.config.init.AbstractLifecycle;
import io.adana.infinite.framework.cache.common.core.cache.support.KeyConvertorParser;
import io.adana.infinite.framework.cache.common.core.function.EncoderParser;
import io.adana.infinite.framework.cache.common.core.template.CacheBuilderTemplate;

/**
 * @author ywb
 * @description:
 * @datetime 2025-06-13 17:34
 * @version: 1.0
 */
public class ConfigProvider extends AbstractLifecycle {


    private CacheProperties jetCacheProperties;

    private GlobalCacheConfig globalCacheConfig;

    private EncoderParser encoderParser;

    private KeyConvertorParser keyConvertorParser;

    // TODO private Consumer<StatInfo> metricsCallback;

    private CacheBuilderTemplate cacheBuilderTemplate;

    @Override
    protected void doInit() throws Exception {

    }

    @Override
    protected void doShutdown() throws Exception {

    }
}
