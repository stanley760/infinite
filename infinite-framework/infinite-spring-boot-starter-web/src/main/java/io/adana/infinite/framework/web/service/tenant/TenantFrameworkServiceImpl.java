package io.adana.infinite.framework.web.service.tenant;

import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import io.adana.infinite.framework.common.system.tenant.TenantCommonApi;
import java.time.Duration;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;

/**
 * 多租户框架 Service 实现类
 *
 * <p>获取租户信息，带 Guava Cache 缓存（1 分钟过期）。
 *
 * @author stanley
 */
@RequiredArgsConstructor
public class TenantFrameworkServiceImpl implements TenantFrameworkService {

    private final TenantCommonApi tenantCommonApi;

    /** 租户 ID 列表缓存 */
    private final LoadingCache<Object, List<Long>> tenantIdsCache =
            buildAsyncReloadingCache(
                    Duration.ofMinutes(1L),
                    new CacheLoader<>() {
                        @Override
                        public List<Long> load(Object key) {
                            return tenantCommonApi.getTenantIdList().getCheckedData();
                        }
                    });

    /** 租户校验缓存 */
    private final LoadingCache<Long, Boolean> validTenantCache =
            buildAsyncReloadingCache(
                    Duration.ofMinutes(1L),
                    new CacheLoader<>() {
                        @Override
                        public Boolean load(Long id) {
                            tenantCommonApi.validTenant(id);
                            return true;
                        }
                    });

    @Override
    @SneakyThrows
    public List<Long> getTenantIds() {
        return tenantIdsCache.get(Boolean.TRUE);
    }

    @Override
    @SneakyThrows
    public void validTenant(Long id) {
        validTenantCache.get(id);
    }

    /** 构建异步刷新的 Guava Cache */
    private static <K, V> LoadingCache<K, V> buildAsyncReloadingCache(
            Duration refreshDuration, CacheLoader<K, V> loader) {
        return com.google.common.cache.CacheBuilder.newBuilder()
                .refreshAfterWrite(refreshDuration)
                .expireAfterWrite(refreshDuration.multipliedBy(2))
                .build(loader);
    }
}
