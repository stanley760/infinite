package io.adana.infinite.framework.cache.jedis.browser;

import io.adana.infinite.framework.cache.core.browser.CacheKeyBrowser;
import io.adana.infinite.framework.cache.core.browser.KeyPageResult;
import io.adana.infinite.framework.cache.core.browser.KeyPatterns;
import io.adana.infinite.framework.cache.core.browser.KeyValuePreview;
import io.adana.infinite.framework.cache.core.browser.PreviewSupport;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.util.CacheUtil;
import io.adana.infinite.framework.cache.jedis.cache.JedisCache;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import redis.clients.jedis.ConnectionPool;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisCluster;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.commands.JedisBinaryCommands;
import redis.clients.jedis.params.ScanParams;
import redis.clients.jedis.resps.ScanResult;

/**
 * Jedis 实现的 key 只读浏览。单机/哨兵走原生 SCAN 游标；集群按节点遍历， 使用「节点序号:游标」复合游标分页。
 *
 * @author stanley
 */
@Slf4j
public class JedisCacheKeyBrowser<K, V> implements CacheKeyBrowser<K, V> {

    @Override
    @SuppressWarnings("unchecked")
    public boolean supports(Cache<K, V> cache) {
        return CacheUtil.getAbstractCache(cache) instanceof JedisCache;
    }

    @Override
    @SuppressWarnings("unchecked")
    public KeyPageResult browse(Cache<K, V> cache, String pattern, String cursor, int limit) {
        JedisCache<K, V> jedisCache = (JedisCache<K, V>) CacheUtil.getAbstractCache(cache);
        String fullPattern = KeyPatterns.fullPattern(jedisCache.config.getKeyPrefix(), pattern);
        int cappedLimit = KeyPatterns.clampLimit(limit);

        UnifiedJedis client = jedisCache.config.getJedis();
        if (client instanceof JedisCluster cluster) {
            return browseCluster(cluster, fullPattern, cursor, cappedLimit);
        }
        if (client != null) {
            return scanWith(client, fullPattern, cursor, cappedLimit);
        }
        try (Jedis jedis = jedisCache.config.getJedisPool().getResource()) {
            return scanWith(jedis, fullPattern, cursor, cappedLimit);
        }
    }

    private KeyPageResult scanWith(
            JedisBinaryCommands jedis, String fullPattern, String cursor, int limit) {
        ScanResult<byte[]> result = scanRaw(jedis, fullPattern, cursor, limit);
        List<KeyPageResult.KeyItem> items = toItems(result.getResult());
        boolean finished = result.isCompleteIteration();
        String next = finished ? null : encodeCursor(result.getCursorAsBytes());
        return KeyPageResult.of(items, next, !finished);
    }

    /** Jedis 与 UnifiedJedis 的公共命令接口（Jedis 并不继承 UnifiedJedis） */
    private ScanResult<byte[]> scanRaw(
            JedisBinaryCommands jedis, String fullPattern, String cursor, int limit) {
        ScanParams params =
                new ScanParams().match(fullPattern.getBytes(StandardCharsets.UTF_8)).count(limit);
        byte[] cursorBytes =
                (cursor == null || cursor.isBlank())
                        ? ScanParams.SCAN_POINTER_START_BINARY
                        : Base64.getDecoder().decode(cursor);
        return jedis.scan(cursorBytes, params);
    }

    /** 集群模式：逐节点 SCAN，复合游标 = 节点序号:Base64游标 */
    private KeyPageResult browseCluster(
            JedisCluster cluster, String fullPattern, String cursor, int limit) {
        List<Map.Entry<String, ConnectionPool>> nodes =
                new ArrayList<>(cluster.getClusterNodes().entrySet());
        nodes.sort(Map.Entry.comparingByKey());

        int startNode = 0;
        String startCursor = null;
        if (cursor != null && cursor.contains(":")) {
            int sep = cursor.indexOf(':');
            try {
                startNode = Integer.parseInt(cursor.substring(0, sep));
                startCursor = cursor.substring(sep + 1);
            } catch (NumberFormatException e) {
                log.warn("invalid cluster browse cursor: {}", cursor);
            }
        }

        List<KeyPageResult.KeyItem> items = new ArrayList<>();
        for (int i = startNode; i < nodes.size() && items.size() < limit; i++) {
            String nodeCursor = (i == startNode) ? startCursor : null;
            try (Jedis jedis = new Jedis(nodes.get(i).getValue().getResource())) {
                while (items.size() < limit) {
                    ScanResult<byte[]> result =
                            scanRaw(jedis, fullPattern, nodeCursor, limit - items.size());
                    items.addAll(toItems(result.getResult()));
                    if (result.isCompleteIteration()) {
                        break;
                    }
                    nodeCursor = encodeCursor(result.getCursorAsBytes());
                    if (items.size() >= limit) {
                        return KeyPageResult.of(items, i + ":" + nodeCursor, true);
                    }
                }
            } catch (Exception e) {
                log.error("scan cluster node {} error", nodes.get(i).getKey(), e);
                // 单节点失败不中断整体浏览，继续下一节点
            }
        }
        return KeyPageResult.of(items, null, false);
    }

    private List<KeyPageResult.KeyItem> toItems(List<byte[]> keys) {
        List<KeyPageResult.KeyItem> items = new ArrayList<>(keys.size());
        for (byte[] key : keys) {
            items.add(
                    KeyPageResult.KeyItem.of(new String(key, StandardCharsets.UTF_8), null, null));
        }
        return items;
    }

    private String encodeCursor(byte[] cursor) {
        return Base64.getEncoder().encodeToString(cursor);
    }

    @Override
    @SuppressWarnings("unchecked")
    public KeyValuePreview preview(Cache<K, V> cache, String key) {
        JedisCache<K, V> jedisCache = (JedisCache<K, V>) CacheUtil.getAbstractCache(cache);
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
        byte[] data;
        Long ttl;
        UnifiedJedis client = jedisCache.config.getJedis();
        if (client != null) {
            data = client.get(keyBytes);
            ttl = client.pttl(keyBytes);
        } else {
            try (Jedis jedis = jedisCache.config.getJedisPool().getResource()) {
                data = jedis.get(keyBytes);
                ttl = jedis.pttl(keyBytes);
            }
        }
        return PreviewSupport.render(key, data, jedisCache.config.getValueDecoder(), ttl);
    }
}
