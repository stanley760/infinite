package io.adana.infinite.framework.cache.common.core.domain.response;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-22 10:25
 * @version: 1.0
 */
@Getter
@Setter
@NoArgsConstructor
public final class CacheValueHolder<V> implements Serializable {
    @Serial
    private static final long serialVersionUID = -7973743507831565203L;
    // Getter和Setter
    private V value;
    private long expireTime;
    private long accessTime;


    public CacheValueHolder(V value, long expireAfterWrite) {
        this.value = value;
        this.accessTime = System.currentTimeMillis();
        this.expireTime = accessTime + expireAfterWrite;
    }

    // 使用Builder模式简化创建过程
    public static <T> Builder<T> builder() {
        return new Builder<>();
    }

    public static class Builder<T> {
        private T value;
        private long expireAfterWrite;

        public Builder<T> value(T value) {
            this.value = value;
            return this;
        }

        public Builder<T> expireAfterWrite(long expireAfterWrite) {
            this.expireAfterWrite = expireAfterWrite;
            return this;
        }

        public CacheValueHolder<T> build() {
            return new CacheValueHolder<>(value, expireAfterWrite);
        }
    }
}