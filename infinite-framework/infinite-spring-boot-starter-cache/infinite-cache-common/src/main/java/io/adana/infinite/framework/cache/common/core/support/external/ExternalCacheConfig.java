package io.adana.infinite.framework.cache.common.core.support.external;

import io.adana.infinite.framework.cache.common.core.annotation.config.CacheConfig;
import io.adana.infinite.framework.cache.common.core.support.decoder.DecoderMap;
import io.adana.infinite.framework.cache.common.core.support.java.JavaValueEncoder;
import lombok.Getter;
import lombok.Setter;

import java.util.function.Function;
import java.util.function.Supplier;

/**
 * @author ywb
 * @description:
 * @datetime 2025-05-26 17:22
 * @version: 1.0
 */
@Getter
@Setter
public class ExternalCacheConfig<K, V> extends CacheConfig<K, V> {

    private Supplier<String> keyPrefixSupplier;
    private Function<Object, byte[]> valueEncoder = JavaValueEncoder.INSTANCE;
    private Function<byte[], Object> valueDecoder = DecoderMap.defaultJavaValueDecoder();
    private String broadcastChannel;

    public String getKeyPrefix() {
        return keyPrefixSupplier == null ? null : keyPrefixSupplier.get();
    }

    public void setKeyPrefix(String keyPrefix) {
        this.keyPrefixSupplier = () -> keyPrefix;
    }

    public static class Builder<K, V> {
        private final ExternalCacheConfig<K, V> config;

        public Builder() {
            config = new ExternalCacheConfig<>();
        }

        public Builder<K, V> keyPrefix(String keyPrefix) {
            config.setKeyPrefix(keyPrefix);
            return this;
        }

        public Builder<K, V> keyPrefixSupplier(Supplier<String> supplier) {
            config.setKeyPrefixSupplier(supplier);
            return this;
        }

        public Builder<K, V> valueEncoder(Function<Object, byte[]> encoder) {
            config.setValueEncoder(encoder);
            return this;
        }

        public Builder<K, V> valueDecoder(Function<byte[], Object> decoder) {
            config.setValueDecoder(decoder);
            return this;
        }

        public Builder<K, V> broadcastChannel(String channel) {
            config.setBroadcastChannel(channel);
            return this;
        }

        public ExternalCacheConfig<K, V> build() {
            return config;
        }
    }
    public static <K, V> Builder<K, V> builder() {
        return new Builder<>();
    }
}
