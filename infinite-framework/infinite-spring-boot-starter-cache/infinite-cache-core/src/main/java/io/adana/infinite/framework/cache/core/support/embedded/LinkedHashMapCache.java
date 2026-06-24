package io.adana.infinite.framework.cache.core.support.embedded;

import io.adana.infinite.framework.cache.core.domain.response.CacheRespCode;
import io.adana.infinite.framework.cache.core.domain.response.CacheValueHolder;
import io.adana.infinite.framework.cache.core.util.Cleaner;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;
import lombok.extern.slf4j.Slf4j;

/**
 * @author ywb
 * @description: the cache used by linkedHashMap.
 * @date 2025-05-28 15:19
 * @version 1.0
 */
@SuppressWarnings({"rawtypes", "unchecked"})
@Slf4j
public class LinkedHashMapCache<K, V> extends AbstractEmbeddedCache<K, V> {

    private final LRUMap cacheMap;
    private final ReentrantLock lock = new ReentrantLock();

    public LinkedHashMapCache(EmbeddedCacheConfig<K, V> config) {
        super(config);
        this.cacheMap = new LRUMap(config.getLimit());
        addToCleaner();
    }

    protected void addToCleaner() {
        Cleaner.add(this);
    }

    @Override
    public <T> T unwrap(Class<T> clazz) {
        if (clazz.equals(LinkedHashMap.class)) {
            return (T) cacheMap;
        }
        throw new IllegalArgumentException(clazz.getName());
    }

    public void cleanExpiredEntry() {
        lock.lock();
        long t = System.currentTimeMillis();
        try {
            for (Iterator it = cacheMap.entrySet().iterator(); it.hasNext(); ) {
                Map.Entry en = (Map.Entry) it.next();
                Object value = en.getValue();
                if (value != null) {
                    CacheValueHolder h;
                    try {
                        h = (CacheValueHolder) value;
                    } catch (ClassCastException e) {
                        // assert false
                        log.error(
                                "value of key {} is not a CacheValueHolder. type={}",
                                en.getKey(),
                                value.getClass());
                        it.remove();
                        continue;
                    }
                    if (t >= h.getExpireTime()) {
                        it.remove();
                    }
                } else {
                    // assert false
                    log.error("key {} is null", en.getKey());
                }
            }
        } finally {
            lock.unlock();
        }
    }

    @Override
    protected CacheValueHolder<V> getValueHolder(Object key) {
        lock.lock();
        try {
            return (CacheValueHolder<V>) cacheMap.get(key);
        } finally {
            lock.unlock();
        }
    }

    @Override
    protected Map<Object, CacheValueHolder<V>> getValueHolders(Collection<Object> keys) {
        lock.lock();
        Map<Object, CacheValueHolder<V>> values = new HashMap<>();
        try {
            for (Object key : keys) {
                CacheValueHolder<V> v = (CacheValueHolder<V>) cacheMap.get(key);
                if (v != null) {
                    values.put(key, v);
                }
            }
        } finally {
            lock.unlock();
        }
        return values;
    }

    @Override
    protected void putValueHolder(Object key, CacheValueHolder<V> valueHolder) {
        lock.lock();
        try {
            cacheMap.put(key, valueHolder);
        } finally {
            lock.unlock();
        }
    }

    @Override
    protected void putAllValueHolders(Map<Object, CacheValueHolder<V>> map) {
        lock.lock();
        try {
            Set<Map.Entry<Object, CacheValueHolder<V>>> set = map.entrySet();
            for (Map.Entry<Object, CacheValueHolder<V>> en : set) {
                cacheMap.put(en.getKey(), en.getValue());
            }
        } finally {
            lock.unlock();
        }
    }

    @Override
    protected boolean evictValueHolder(Object key) {
        lock.lock();
        try {
            return cacheMap.remove(key) != null;
        } finally {
            lock.unlock();
        }
    }

    @Override
    protected void evictAllValueHolders(Collection<Object> keys) {
        lock.lock();
        try {
            for (Object k : keys) {
                cacheMap.remove(k);
            }
        } finally {
            lock.unlock();
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    protected boolean putIfAbsentValueHolder(Object key, CacheValueHolder<V> valueHolder) {
        lock.lock();
        try {
            CacheValueHolder<V> h = (CacheValueHolder<V>) cacheMap.get(key);
            if (h == null || parseHolderResult(h).getResultCode() == CacheRespCode.EXPIRED) {
                cacheMap.put(key, valueHolder);
                return true;
            } else {
                return false;
            }
        } finally {
            lock.unlock();
        }
    }

    // 内部LRU缓存实现
    static final class LRUMap extends LinkedHashMap<Object, Object> {

        private final int max;

        public LRUMap(int max) {
            super((int) (max * 1.4f), 0.75f, true);
            this.max = max;
        }

        @Override
        protected boolean removeEldestEntry(Map.Entry<Object, Object> eldest) {
            return size() > max;
        }
    }
}
