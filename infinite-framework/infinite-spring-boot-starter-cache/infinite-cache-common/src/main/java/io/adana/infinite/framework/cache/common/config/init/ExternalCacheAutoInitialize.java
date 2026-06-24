package io.adana.infinite.framework.cache.common.config.init;

import io.adana.infinite.framework.cache.core.builder.ExternalCacheBuilder;
import io.adana.infinite.framework.cache.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.core.domain.ConfigProperty;
import io.adana.infinite.framework.cache.core.function.ParserFunction;

/**
 * @author stanley
 * @description:
 * @date 2026-02-10 11:18
 * @version 1.0
 */
public abstract class ExternalCacheAutoInitialize<T extends ExternalCacheBuilder<T>>
        extends AbstractCacheInitialize<T> {

    protected void parseGeneralConfig(ExternalCacheBuilder<T> builder, ConfigProperty ct) {
        super.parseGeneralConfig(builder, ct);
        builder.setKeyPrefix(ct.getProperty("keyPrefix"));
        builder.setBroadcastChannel(parseBroadcastChannel(ct));
        builder.setValueEncoder(
                new ParserFunction(
                        ct.getProperty("valueEncoder", CacheConstant.DEFAULT_SERIAL_POLICY)));
        builder.setValueDecoder(
                new ParserFunction(
                        ct.getProperty("valueDecoder", CacheConstant.DEFAULT_SERIAL_POLICY)));
    }

    protected String parseBroadcastChannel(ConfigProperty ct) {
        String broadcastChannel = ct.getProperty("broadcastChannel");
        return (broadcastChannel != null && !broadcastChannel.trim().isEmpty())
                ? broadcastChannel.trim()
                : null;
    }
}
