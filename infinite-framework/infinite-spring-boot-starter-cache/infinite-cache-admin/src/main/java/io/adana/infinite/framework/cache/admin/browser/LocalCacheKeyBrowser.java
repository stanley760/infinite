package io.adana.infinite.framework.cache.admin.browser;

import io.adana.infinite.framework.cache.core.browser.CacheKeyBrowser;
import io.adana.infinite.framework.cache.core.browser.KeyPageResult;
import io.adana.infinite.framework.cache.core.browser.KeyPatterns;
import io.adana.infinite.framework.cache.core.browser.KeyValuePreview;
import io.adana.infinite.framework.cache.core.browser.PreviewSupport;
import io.adana.infinite.framework.cache.core.domain.response.CacheValueHolder;
import io.adana.infinite.framework.cache.core.support.AbstractCache;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.support.embedded.AbstractEmbeddedCache;
import io.adana.infinite.framework.cache.core.support.embedded.CaffeineCache;
import io.adana.infinite.framework.cache.core.util.CacheUtil;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/**
 * 本地缓存（Caffeine / LinkedHashMap）的进程内 key 只读浏览。
 *
 * <p>内存遍历 + glob 匹配，offset 型游标；本地缓存容量有限（limit），遍历成本可控。
 *
 * @author stanley
 */
@Slf4j
@SuppressWarnings({"rawtypes", "unchecked"})
public class LocalCacheKeyBrowser<K, V> implements CacheKeyBrowser<K, V> {

    @Override
    public boolean supports(Cache<K, V> cache) {
        return CacheUtil.getAbstractCache(cache) instanceof AbstractEmbeddedCache;
    }

    @Override
    public KeyPageResult browse(Cache<K, V> cache, String pattern, String cursor, int limit) {
        Map<Object, Object> map = localMap(cache);
        String glob = (pattern == null || pattern.isBlank()) ? "*" : pattern;
        int cappedLimit = KeyPatterns.clampLimit(limit);
        int offset = KeyPatterns.parseOffset(cursor);

        List<KeyPageResult.KeyItem> items = new ArrayList<>();
        int matched = 0;
        boolean hasMore = false;
        for (Map.Entry<Object, Object> entry : map.entrySet()) {
            String keyStr = String.valueOf(entry.getKey());
            if (!KeyPatterns.matches(glob, keyStr)) {
                continue;
            }
            matched++;
            if (matched <= offset) {
                continue;
            }
            if (items.size() < cappedLimit) {
                items.add(KeyPageResult.KeyItem.of(keyStr, ttlOf(entry.getValue()), null));
            } else {
                hasMore = true;
                break;
            }
        }
        return KeyPageResult.of(
                items, hasMore ? String.valueOf(offset + items.size()) : null, hasMore);
    }

    @Override
    public KeyValuePreview preview(Cache<K, V> cache, String key) {
        Map<Object, Object> map = localMap(cache);
        for (Map.Entry<Object, Object> entry : map.entrySet()) {
            if (String.valueOf(entry.getKey()).equals(key)) {
                Object holder = entry.getValue();
                Object value = holder instanceof CacheValueHolder<?> h ? h.getValue() : holder;
                return PreviewSupport.renderValue(key, value, ttlOf(holder));
            }
        }
        return KeyValuePreview.notExists(key);
    }

    private Map<Object, Object> localMap(Cache<K, V> cache) {
        AbstractCache<K, V> abs = CacheUtil.getAbstractCache(cache);
        if (abs instanceof CaffeineCache) {
            com.github.benmanes.caffeine.cache.Cache<Object, Object> caffeine =
                    abs.unwrap(com.github.benmanes.caffeine.cache.Cache.class);
            return (Map) caffeine.asMap();
        }
        return abs.unwrap(LinkedHashMap.class);
    }

    private Long ttlOf(Object holder) {
        if (holder instanceof CacheValueHolder<?> h && h.getExpireTime() > 0) {
            return Math.max(0, h.getExpireTime() - System.currentTimeMillis());
        }
        return null;
    }
}
