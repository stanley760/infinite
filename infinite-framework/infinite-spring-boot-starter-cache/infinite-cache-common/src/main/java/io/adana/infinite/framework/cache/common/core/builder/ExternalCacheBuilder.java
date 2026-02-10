package io.adana.infinite.framework.cache.common.core.builder;

import io.adana.infinite.framework.cache.common.core.support.external.ExternalCacheConfig;
import io.adana.infinite.framework.cache.common.core.manager.BroadcastManager;
import io.adana.infinite.framework.cache.common.core.manager.CacheManager;

import java.util.function.Function;
import java.util.function.Supplier;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-28 15:43
 * @version: 1.0
 */
public class ExternalCacheBuilder<T extends ExternalCacheBuilder<T>> extends AbstractCacheBuilder<T> {

    @Override
    @SuppressWarnings("unchecked")
    public <K, V> ExternalCacheConfig<K, V> getConfig() {
        if (config == null) {
            config = new ExternalCacheConfig<>();
        }
        return (ExternalCacheConfig<K, V>) config;
    }

    public boolean supportBroadcast() {
        return false;
    }

    public <K, V> BroadcastManager<K, V> createBroadcastManager(CacheManager<K, V> cacheManager) {
        //todo
        return null;
    }

    public T broadcastChannel(String broadcastChannel) {
        getConfig().setBroadcastChannel(broadcastChannel);
        return self();
    }

    public void setBroadcastChannel(String broadcastChannel) {
        getConfig().setBroadcastChannel(broadcastChannel);
    }

    public T keyPrefix(String keyPrefix) {
        getConfig().setKeyPrefixSupplier(() -> keyPrefix);
        return self();
    }

    public T keyPrefixSupplier(Supplier<String> keyPrefixSupplier) {
        getConfig().setKeyPrefixSupplier(keyPrefixSupplier);
        return self();
    }

    public T valueEncoder(Function<Object, byte[]> valueEncoder) {
        getConfig().setValueEncoder(valueEncoder);
        return self();
    }

    public T valueDecoder(Function<byte[], Object> valueDecoder) {
        getConfig().setValueDecoder(valueDecoder);
        return self();
    }

    public void setKeyPrefix(String keyPrefix) {
        if (keyPrefix != null) {
            getConfig().setKeyPrefixSupplier(() -> keyPrefix);
        } else {
            getConfig().setKeyPrefixSupplier(null);
        }
    }

    public void setKeyPrefixSupplier(Supplier<String> keyPrefixSupplier) {
        getConfig().setKeyPrefixSupplier(keyPrefixSupplier);
    }

    public void setValueEncoder(Function<Object, byte[]> valueEncoder) {
        getConfig().setValueEncoder(valueEncoder);
    }

    public void setValueDecoder(Function<byte[], Object> valueDecoder) {
        getConfig().setValueDecoder(valueDecoder);
    }
}
