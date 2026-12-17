package io.adana.infinite.framework.cache.core.support.multi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.adana.infinite.framework.cache.core.builder.EmbeddedCacheBuilder;
import io.adana.infinite.framework.cache.core.builder.MultiLevelCacheBuilder;
import io.adana.infinite.framework.cache.core.function.CacheLoader;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.support.LoadingCache;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * MultiLevelCache 写入路径回归测试。
 *
 * <p>历史 bug：operatePut 回调自身 putWrapper，经 AbstractCache.putWrapper 再次分派回 operatePut， 任何 MIXED 缓存写入（含
 * CacheLoader 回填）都会 StackOverflowError。
 *
 * <p>用两个 LinkedHashMap 本地缓存分别充当 L1/L2，无需 Redis。
 */
class MultiLevelCacheTest {

    private Cache<String, String> newSubCache() {
        return new EmbeddedCacheBuilder()
                .withLinkedHashMap()
                .expireAfterWrite(10, TimeUnit.MINUTES)
                .limit(100)
                .buildCache();
    }

    private Cache<String, String> newMultiLevelCache(
            Cache<String, String> l1, Cache<String, String> l2, boolean useExpireOfSubCache) {
        return MultiLevelCacheBuilder.createMultiLevelCacheBuilder()
                .addCache(l1, l2)
                .useExpireOfSubCache(useExpireOfSubCache)
                .expireAfterWrite(10, TimeUnit.MINUTES)
                .buildCache();
    }

    @Test
    void put_writesBothLevels_useExpireOfSubCacheFalse() {
        Cache<String, String> l1 = newSubCache();
        Cache<String, String> l2 = newSubCache();
        Cache<String, String> multi = newMultiLevelCache(l1, l2, false);

        multi.put("k", "v");

        assertEquals("v", l1.get("k"));
        assertEquals("v", l2.get("k"));
        assertEquals("v", multi.get("k"));
    }

    @Test
    void put_writesBothLevels_useExpireOfSubCacheTrue() {
        Cache<String, String> l1 = newSubCache();
        Cache<String, String> l2 = newSubCache();
        Cache<String, String> multi = newMultiLevelCache(l1, l2, true);

        multi.put("k", "v");

        assertEquals("v", l1.get("k"));
        assertEquals("v", l2.get("k"));
    }

    @Test
    void put_withExplicitExpire_writesBothLevels() {
        Cache<String, String> l1 = newSubCache();
        Cache<String, String> l2 = newSubCache();
        Cache<String, String> multi = newMultiLevelCache(l1, l2, false);

        multi.put("k", "v", 10, TimeUnit.MINUTES);

        assertEquals("v", l1.get("k"));
        assertEquals("v", l2.get("k"));
    }

    @Test
    void putAll_writesBothLevels() {
        Cache<String, String> l1 = newSubCache();
        Cache<String, String> l2 = newSubCache();
        Cache<String, String> multi = newMultiLevelCache(l1, l2, true);

        multi.putAll(Map.of("a", "1", "b", "2"));

        assertEquals("1", l1.get("a"));
        assertEquals("2", l2.get("b"));
    }

    @Test
    void get_remoteHit_fillsLocal() {
        Cache<String, String> l1 = newSubCache();
        Cache<String, String> l2 = newSubCache();
        Cache<String, String> multi = newMultiLevelCache(l1, l2, true);

        l2.put("k", "v");
        assertNull(l1.get("k"));

        assertEquals("v", multi.get("k"));
        assertEquals("v", l1.get("k"));
    }

    @Test
    void evict_removesBothLevels() {
        Cache<String, String> l1 = newSubCache();
        Cache<String, String> l2 = newSubCache();
        Cache<String, String> multi = newMultiLevelCache(l1, l2, false);

        multi.put("k", "v");
        multi.evict("k");

        assertNull(l1.get("k"));
        assertNull(l2.get("k"));
        assertNull(multi.get("k"));
    }

    @Test
    void loadingCache_loaderBackfill_doesNotRecurse() {
        Cache<String, String> l1 = newSubCache();
        Cache<String, String> l2 = newSubCache();
        Cache<String, String> multi = newMultiLevelCache(l1, l2, true);

        AtomicInteger loadCount = new AtomicInteger();
        CacheLoader<String, String> loader =
                key -> {
                    loadCount.incrementAndGet();
                    return "loaded-" + key;
                };
        multi.config().setLoader(loader);
        LoadingCache<String, String> loading = new LoadingCache<>(multi);

        assertEquals("loaded-k", loading.get("k"));
        // 回填到两级缓存，第二次命中不再回源
        assertEquals("loaded-k", loading.get("k"));
        assertEquals(1, loadCount.get());
        assertEquals("loaded-k", l1.get("k"));
        assertEquals("loaded-k", l2.get("k"));
    }
}
