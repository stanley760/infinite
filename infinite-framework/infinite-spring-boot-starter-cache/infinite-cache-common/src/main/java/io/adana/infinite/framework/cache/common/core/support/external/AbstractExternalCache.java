package io.adana.infinite.framework.cache.common.core.support.external;

import io.adana.infinite.framework.cache.common.core.annotation.KeyConvertor;
import io.adana.infinite.framework.cache.common.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.common.core.exception.CacheException;
import io.adana.infinite.framework.cache.common.core.support.AbstractCache;
import io.adana.infinite.framework.cache.common.core.support.RefreshCache;
import io.adana.infinite.framework.cache.common.core.util.ExternalKeyUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;

/**
 * @author stanley
 * @description: The abstract external cache provides some common functionality for external cache implementations,
 * such as jedis, lettuce, redisson, etc.
 * @datetime 2025-05-26 17:17
 * @version: 1.0
 */
@Slf4j
public abstract class AbstractExternalCache<K, V> extends AbstractCache<K, V> {

    private final ExternalCacheConfig<K, V> config;

    public AbstractExternalCache(ExternalCacheConfig<K, V> config) {
        this.config = config;
        checkConfig();
    }

    protected void checkConfig() {
        if (config.getValueEncoder() == null) {
            throw new CacheConfigException("no value encoder");
        }
        if (config.getValueDecoder() == null) {
            throw new CacheConfigException("no value decoder");
        }
        if (config.getKeyPrefix() == null) {
            throw new CacheConfigException("keyPrefix is required");
        }
    }

    public byte[] buildKey(K key) {
        try {
            Object newKey = key;
            if (config.getKeyConvertor() != null && config.getKeyConvertor() instanceof KeyConvertor && !isPreservedKey(key)) {
                newKey = config.getKeyConvertor().apply(key);
            }
            return ExternalKeyUtil.buildKeyAfterConvert(newKey, config.getKeyPrefix());
        } catch (IOException e) {
            throw new CacheException(e);
        }
    }

    private boolean isPreservedKey(Object key) {
        if (key instanceof byte[] keyBytes) {
            return endWith(keyBytes, RefreshCache.LOCK_KEY_SUFFIX)
                    || endWith(keyBytes, RefreshCache.TIMESTAMP_KEY_SUFFIX);
        }
        return false;
    }

    private boolean endWith(byte[] key, byte[] suffix) {
        int len = suffix.length;
        if (key.length < len) {
            return false;
        }
        int startPos = key.length - len;
        for (int i = 0; i < len; i++) {
            if (key[startPos + i] != suffix[i]) {
                return false;
            }
        }
        return true;
    }

    /**
     * 默认实现：不支持 Lua 脚本
     * 子类（如 JedisCache、RedissonCache）可以覆盖此方法以提供 Lua 脚本支持
     */
    @Override
    public abstract Object evalLuaScript(String script, K key, Object... args);
}
