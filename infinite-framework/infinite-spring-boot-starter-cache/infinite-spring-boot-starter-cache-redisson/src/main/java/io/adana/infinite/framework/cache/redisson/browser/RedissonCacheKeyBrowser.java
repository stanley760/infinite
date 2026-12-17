package io.adana.infinite.framework.cache.redisson.browser;

import io.adana.infinite.framework.cache.core.browser.CacheKeyBrowser;
import io.adana.infinite.framework.cache.core.browser.KeyPageResult;
import io.adana.infinite.framework.cache.core.browser.KeyPatterns;
import io.adana.infinite.framework.cache.core.browser.KeyValuePreview;
import io.adana.infinite.framework.cache.core.browser.PreviewSupport;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.support.external.ExternalCacheConfig;
import io.adana.infinite.framework.cache.core.util.CacheUtil;
import io.adana.infinite.framework.cache.redisson.cache.RedissonCache;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.ByteArrayCodec;

/**
 * Redisson 实现的 key 只读浏览。getKeysByPattern 底层为 SCAN； 游标为 offset 型（迭代器无法跨调用恢复，按偏移量跳过）。
 *
 * @author stanley
 */
@Slf4j
public class RedissonCacheKeyBrowser<K, V> implements CacheKeyBrowser<K, V> {

    @Override
    public boolean supports(Cache<K, V> cache) {
        return CacheUtil.getAbstractCache(cache) instanceof RedissonCache;
    }

    @Override
    @SuppressWarnings("unchecked")
    public KeyPageResult browse(Cache<K, V> cache, String pattern, String cursor, int limit) {
        Cache<K, V> abstractCache = CacheUtil.getAbstractCache(cache);
        ExternalCacheConfig<K, V> config = (ExternalCacheConfig<K, V>) abstractCache.config();
        String fullPattern = KeyPatterns.fullPattern(config.getKeyPrefix(), pattern);
        int cappedLimit = KeyPatterns.clampLimit(limit);
        int offset = KeyPatterns.parseOffset(cursor);

        RedissonClient redisson = abstractCache.unwrap(RedissonClient.class);
        Iterator<String> iterator =
                redisson.getKeys().getKeysByPattern(fullPattern, cappedLimit).iterator();

        List<KeyPageResult.KeyItem> items = new ArrayList<>();
        int skipped = 0;
        while (iterator.hasNext() && skipped < offset) {
            iterator.next();
            skipped++;
        }
        while (iterator.hasNext() && items.size() < cappedLimit) {
            items.add(KeyPageResult.KeyItem.of(iterator.next(), null, null));
        }
        boolean hasMore = iterator.hasNext();
        return KeyPageResult.of(
                items, hasMore ? String.valueOf(offset + items.size()) : null, hasMore);
    }

    @Override
    @SuppressWarnings("unchecked")
    public KeyValuePreview preview(Cache<K, V> cache, String key) {
        Cache<K, V> abstractCache = CacheUtil.getAbstractCache(cache);
        ExternalCacheConfig<K, V> config = (ExternalCacheConfig<K, V>) abstractCache.config();
        RedissonClient redisson = abstractCache.unwrap(RedissonClient.class);

        RBucket<byte[]> bucket = redisson.getBucket(key, ByteArrayCodec.INSTANCE);
        byte[] data = bucket.get();
        Long ttl = bucket.remainTimeToLive();
        return PreviewSupport.render(key, data, config.getValueDecoder(), ttl);
    }
}
