package io.adana.infinite.framework.cache.common.core.cache.embedded;

import io.adana.infinite.framework.cache.common.core.cache.AbstractCache;
import io.adana.infinite.framework.cache.common.core.cache.CacheConfig;
import io.adana.infinite.framework.cache.common.core.domain.response.*;
import io.adana.infinite.framework.cache.common.core.lock.AutoReleaseLock;
import io.adana.infinite.framework.cache.common.core.lock.LockService;
import io.adana.infinite.framework.cache.common.core.lock.local.LocalLockService;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-28 14:43
 * @version: 1.0
 */
public abstract class AbstractEmbeddedCache<K, V> extends AbstractCache<K, V> {

    protected EmbeddedCacheConfig<K, V> config;
    private final ReentrantLock lock = new ReentrantLock();
    private final LockService lockService;

    public AbstractEmbeddedCache(EmbeddedCacheConfig<K, V> config) {
        this.config = config;
        this.lockService = new LocalLockService(100);
    }

    @Override
    public CacheConfig<K, V> config() {
        return config;
    }

    public Object buildKey(K key) {
        Object newKey = key;
        Function<K, Object> keyConvertor = config.getKeyConvertor();
        if (keyConvertor != null) {
            newKey = keyConvertor.apply(key);
        }
        return newKey;
    }

    @Override
    protected CacheGetResp<V> operateGet(K key) {
        Object newKey = buildKey(key);
        CacheValueHolder<V> holder = getValueHolder(newKey);
        return parseHolderResult(holder);
    }

    protected abstract CacheValueHolder<V> getValueHolder(Object key);

    protected abstract Map<Object, CacheValueHolder<V>> getValueHolders(Collection<Object> keys);

    protected abstract void putValueHolder(Object key, CacheValueHolder<V> valueHolder);

    protected abstract void putAllValueHolders(Map<Object, CacheValueHolder<V>> map);

    protected abstract boolean evictValueHolder(Object key);

    protected abstract void evictAllValueHolders(Collection<Object> keys);

    protected abstract boolean putIfAbsentValueHolder(Object key, CacheValueHolder<V> valueHolder);

    protected CacheGetResp<V> parseHolderResult(CacheValueHolder<V> holder) {
        long now = System.currentTimeMillis();
        if (holder == null) {
            return CacheGetResp.NOT_EXISTS_WITHOUT_MSG;
        } else if (now >= holder.getExpireTime()) {
            return CacheGetResp.EXPIRED_WITHOUT_MSG;
        } else {
            lock.lock();
            try{
                long accessTime = holder.getAccessTime();
                if (config.isExpireAfterAccess()) {
                    long expireAfterAccess = config.getExpireAfterAccessIn();
                    if (now >= accessTime + expireAfterAccess) {
                        return CacheGetResp.EXPIRED_WITHOUT_MSG;
                    }
                }
                holder.setAccessTime(now);
            }finally {
                lock.unlock();
            }

            return new CacheGetResp<>(CacheRespCode.SUCCESS, null, holder);
        }
    }

    @Override
    protected MultiGetResp<K, V> operateGetAll(Set<? extends K> keys) {
        ArrayList<K> keyList = new ArrayList<>(keys.size());
        ArrayList<Object> newKeyList = new ArrayList<>(keys.size());
        keys.forEach((k) -> {
            Object newKey = buildKey(k);
            keyList.add(k);
            newKeyList.add(newKey);
        });
        Map<Object, CacheValueHolder<V>> innerResultMap = getValueHolders(newKeyList);
        Map<K, CacheGetResp<V>> resultMap = new HashMap<>();
        for (int i = 0; i < keyList.size(); i++) {
            K key = keyList.get(i);
            Object newKey = newKeyList.get(i);
            CacheValueHolder<V> holder = innerResultMap.get(newKey);
            resultMap.put(key, parseHolderResult(holder));
        }
        return new MultiGetResp<>(CacheRespCode.SUCCESS, null, resultMap);
    }

    @Override
    protected CacheResp operatePut(K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        CacheValueHolder<V> cacheObject = new CacheValueHolder<>(value, timeUnit.toMillis(expireAfterWrite));
        putValueHolder(buildKey(key), cacheObject);
        return CacheResp.SUCCESS_WITHOUT_MSG;
    }

    @Override
    protected CacheResp operatePutAll(Map<? extends K, ? extends V> map, long expireAfterWrite, TimeUnit timeUnit) {
        HashMap<Object, CacheValueHolder<V>> newKeyMap = new HashMap<>();
        for (Map.Entry<? extends K, ? extends V> en : map.entrySet()) {
            CacheValueHolder<V> cacheObject = new CacheValueHolder<>(en.getValue(), timeUnit.toMillis(expireAfterWrite));
            newKeyMap.put(buildKey(en.getKey()), cacheObject);
        }
        putAllValueHolders(newKeyMap);
        return CacheResp.SUCCESS_WITHOUT_MSG;
    }

    @Override
    protected CacheResp operateEvict(K key) {
        evictValueHolder(buildKey(key));
        return CacheResp.SUCCESS_WITHOUT_MSG;
    }

    @Override
    protected CacheResp operateEvictAll(Set<? extends K> keys) {
        Set<Object> newKeys = keys.stream().map(this::buildKey).collect(Collectors.toSet());
        evictAllValueHolders(newKeys);
        return CacheResp.SUCCESS_WITHOUT_MSG;
    }


    @Override
    protected CacheResp operatePutIfAbsent(K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        CacheValueHolder<V> cacheObject = new CacheValueHolder<>(value, timeUnit.toMillis(expireAfterWrite));
        if (putIfAbsentValueHolder(buildKey(key), cacheObject)) {
            return CacheResp.SUCCESS_WITHOUT_MSG;
        } else {
            return CacheResp.EXISTS_WITHOUT_MSG;
        }
    }

    @Override
    public AutoReleaseLock tryLock(K key, long expire, TimeUnit timeUnit) {
        return lockService.tryLock(key, expire, timeUnit);
    }
}
