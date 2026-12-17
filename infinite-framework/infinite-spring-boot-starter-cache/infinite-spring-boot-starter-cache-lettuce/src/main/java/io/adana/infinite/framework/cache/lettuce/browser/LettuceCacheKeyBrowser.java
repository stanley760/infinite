package io.adana.infinite.framework.cache.lettuce.browser;

import io.adana.infinite.framework.cache.core.browser.CacheKeyBrowser;
import io.adana.infinite.framework.cache.core.browser.KeyPageResult;
import io.adana.infinite.framework.cache.core.browser.KeyPatterns;
import io.adana.infinite.framework.cache.core.browser.KeyValuePreview;
import io.adana.infinite.framework.cache.core.browser.PreviewSupport;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.support.external.ExternalCacheConfig;
import io.adana.infinite.framework.cache.core.util.CacheUtil;
import io.adana.infinite.framework.cache.lettuce.cache.LettuceRedisCache;
import io.lettuce.core.KeyScanCursor;
import io.lettuce.core.ScanArgs;
import io.lettuce.core.ScanCursor;
import io.lettuce.core.api.sync.RedisKeyCommands;
import io.lettuce.core.api.sync.RedisStringCommands;
import io.lettuce.core.cluster.api.sync.RedisClusterCommands;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

/**
 * Lettuce 实现的 key 只读浏览，使用原生 SCAN 游标（单机与集群均由 Lettuce 处理）。
 *
 * @author stanley
 */
@Slf4j
public class LettuceCacheKeyBrowser<K, V> implements CacheKeyBrowser<K, V> {

    @Override
    public boolean supports(Cache<K, V> cache) {
        return CacheUtil.getAbstractCache(cache) instanceof LettuceRedisCache;
    }

    @Override
    @SuppressWarnings("unchecked")
    public KeyPageResult browse(Cache<K, V> cache, String pattern, String cursor, int limit) {
        Cache<K, V> abstractCache = CacheUtil.getAbstractCache(cache);
        ExternalCacheConfig<K, V> config = (ExternalCacheConfig<K, V>) abstractCache.config();
        String fullPattern = KeyPatterns.fullPattern(config.getKeyPrefix(), pattern);
        int cappedLimit = KeyPatterns.clampLimit(limit);

        RedisKeyCommands<byte[], byte[]> keyCommands = keyCommands(abstractCache);
        ScanArgs args =
                ScanArgs.Builder.matches(fullPattern.getBytes(StandardCharsets.UTF_8))
                        .limit(cappedLimit);
        ScanCursor scanCursor =
                (cursor == null || cursor.isBlank()) ? ScanCursor.INITIAL : ScanCursor.of(cursor);
        KeyScanCursor<byte[]> result = keyCommands.scan(scanCursor, args);

        List<KeyPageResult.KeyItem> items = new ArrayList<>();
        for (byte[] key : result.getKeys()) {
            items.add(
                    KeyPageResult.KeyItem.of(new String(key, StandardCharsets.UTF_8), null, null));
        }
        boolean finished = result.isFinished();
        return KeyPageResult.of(items, finished ? null : result.getCursor(), !finished);
    }

    @Override
    @SuppressWarnings("unchecked")
    public KeyValuePreview preview(Cache<K, V> cache, String key) {
        Cache<K, V> abstractCache = CacheUtil.getAbstractCache(cache);
        ExternalCacheConfig<K, V> config = (ExternalCacheConfig<K, V>) abstractCache.config();
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);

        RedisClusterCommands<byte[], byte[]> commands =
                abstractCache.unwrap(RedisClusterCommands.class);
        byte[] data = ((RedisStringCommands<byte[], byte[]>) commands).get(keyBytes);
        Long ttl = ((RedisKeyCommands<byte[], byte[]>) commands).pttl(keyBytes);
        return PreviewSupport.render(key, data, config.getValueDecoder(), ttl);
    }

    @SuppressWarnings("unchecked")
    private RedisKeyCommands<byte[], byte[]> keyCommands(Cache<K, V> cache) {
        // unwrap 返回的同步命令对象同时实现 RedisKeyCommands（单机 RedisCommands / 集群高级命令均如此）
        return (RedisKeyCommands<byte[], byte[]>) cache.unwrap(RedisClusterCommands.class);
    }
}
