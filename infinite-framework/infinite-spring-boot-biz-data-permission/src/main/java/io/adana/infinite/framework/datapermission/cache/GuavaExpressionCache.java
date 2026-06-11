package io.adana.infinite.framework.datapermission.cache;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import io.adana.infinite.framework.datapermission.config.DataPermissionProperties;
import io.adana.infinite.framework.datapermission.core.DataPermissionExpression;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

/**
 * 基于 Guava LoadingCache 的表达式缓存实现
 * <p>
 * 缓存键格式: mappedStatementId + ":" + userId
 * 缓存值: 该用户对该 MappedStatement 的所有权限表达式列表
 * </p>
 * <p>
 * 复用项目已有的 CacheUtils 设计模式，使用 Guava LoadingCache 实现。
 * </p>
 *
 * @author stanley
 */
@Slf4j
public class GuavaExpressionCache implements DataPermissionExpressionCache {

    private final LoadingCache<String, List<DataPermissionExpression>> cache;

    public GuavaExpressionCache(DataPermissionProperties properties) {
        DataPermissionProperties.CacheConfig cacheConfig = properties.getCache();

        this.cache = CacheBuilder.newBuilder()
                .maximumSize(cacheConfig.getMaximumSize())
                .expireAfterWrite(cacheConfig.getExpireAfterWrite().toMillis(), TimeUnit.MILLISECONDS)
                .recordStats() // 启用统计，支持命中率监控
                .build(new CacheLoader<>() {
                    @Override
                    public List<DataPermissionExpression> load(String key) {
                        // 返回 null 标记缓存未命中，由调用方填充
                        return null;
                    }
                });

        log.info("[DataPermission] Expression cache initialized: maxSize={}, expireAfterWrite={}",
                cacheConfig.getMaximumSize(), cacheConfig.getExpireAfterWrite());
    }

    @Override
    public String buildCacheKey(String mappedStatementId, Long userId) {
        return mappedStatementId + ":" + userId;
    }

    @Override
    public List<DataPermissionExpression> get(String cacheKey) {
        try {
            return cache.getIfPresent(cacheKey);
        } catch (Exception e) {
            log.warn("[DataPermission] Cache get failed for key: {}", cacheKey, e);
            return null;
        }
    }

    @Override
    public void put(String cacheKey, List<DataPermissionExpression> expressions) {
        cache.put(cacheKey, expressions);
        log.debug("[DataPermission] Cache put: key={}, expressionCount={}", cacheKey,
                expressions != null ? expressions.size() : 0);
    }

    @Override
    public void invalidate(String cacheKey) {
        cache.invalidate(cacheKey);
        log.debug("[DataPermission] Cache invalidated: key={}", cacheKey);
    }

    @Override
    public void invalidateAll() {
        cache.invalidateAll();
        log.info("[DataPermission] All cache invalidated");
    }

    @Override
    public double getHitRate() {
        return cache.stats().hitRate();
    }
}
