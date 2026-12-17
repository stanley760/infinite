package io.adana.infinite.framework.cache.springdata.browser;

import io.adana.infinite.framework.cache.core.browser.CacheKeyBrowser;
import io.adana.infinite.framework.cache.core.browser.KeyPageResult;
import io.adana.infinite.framework.cache.core.browser.KeyPatterns;
import io.adana.infinite.framework.cache.core.browser.KeyValuePreview;
import io.adana.infinite.framework.cache.core.browser.PreviewSupport;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.support.external.ExternalCacheConfig;
import io.adana.infinite.framework.cache.core.util.CacheUtil;
import io.adana.infinite.framework.cache.springdata.cache.RedisSpringDataCache;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;

/**
 * Spring Data Redis 实现的 key 只读浏览。SCAN 增量遍历； 游标为 offset 型（Spring Data 的 Cursor 不支持按游标号恢复，按偏移量跳过）。
 *
 * @author stanley
 */
@Slf4j
public class SpringDataCacheKeyBrowser<K, V> implements CacheKeyBrowser<K, V> {

    @Override
    public boolean supports(Cache<K, V> cache) {
        return CacheUtil.getAbstractCache(cache) instanceof RedisSpringDataCache;
    }

    @Override
    @SuppressWarnings("unchecked")
    public KeyPageResult browse(Cache<K, V> cache, String pattern, String cursor, int limit) {
        Cache<K, V> abstractCache = CacheUtil.getAbstractCache(cache);
        ExternalCacheConfig<K, V> config = (ExternalCacheConfig<K, V>) abstractCache.config();
        String fullPattern = KeyPatterns.fullPattern(config.getKeyPrefix(), pattern);
        int cappedLimit = KeyPatterns.clampLimit(limit);
        int offset = KeyPatterns.parseOffset(cursor);

        RedisConnectionFactory factory = abstractCache.unwrap(RedisConnectionFactory.class);
        List<KeyPageResult.KeyItem> items = new ArrayList<>();
        boolean hasMore = false;
        ScanOptions options =
                ScanOptions.scanOptions().match(fullPattern).count(cappedLimit).build();
        try (RedisConnection connection = factory.getConnection();
                Cursor<byte[]> scanCursor = connection.keyCommands().scan(options)) {
            int skipped = 0;
            while (scanCursor.hasNext() && skipped < offset) {
                scanCursor.next();
                skipped++;
            }
            while (scanCursor.hasNext() && items.size() < cappedLimit) {
                items.add(
                        KeyPageResult.KeyItem.of(
                                new String(scanCursor.next(), StandardCharsets.UTF_8), null, null));
            }
            hasMore = scanCursor.hasNext();
        } catch (Exception e) {
            log.error("springdata scan error, pattern={}", fullPattern, e);
            throw e;
        }
        return KeyPageResult.of(
                items, hasMore ? String.valueOf(offset + items.size()) : null, hasMore);
    }

    @Override
    @SuppressWarnings("unchecked")
    public KeyValuePreview preview(Cache<K, V> cache, String key) {
        Cache<K, V> abstractCache = CacheUtil.getAbstractCache(cache);
        ExternalCacheConfig<K, V> config = (ExternalCacheConfig<K, V>) abstractCache.config();
        RedisConnectionFactory factory = abstractCache.unwrap(RedisConnectionFactory.class);
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
        try (RedisConnection connection = factory.getConnection()) {
            byte[] data = connection.stringCommands().get(keyBytes);
            Long ttl = connection.keyCommands().pTtl(keyBytes);
            return PreviewSupport.render(key, data, config.getValueDecoder(), ttl);
        }
    }
}
