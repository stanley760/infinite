package io.adana.infinite.framework.cache.config;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * @author stanley
 * @description:
 * @date 2025-06-17 11:24
 * @version 1.0
 */
@Getter
@Setter
public class CacheInvokeConfig<K, V> {

    private CacheExtendAnnotationConfig<K, V>  cacheExtendAnnotationConfig;

    private List<CacheInvalidateAnnotationConfig<K, V>> invalidateAnnoConfigs;

    private CacheUpdateAnnotationConfig<K, V> updateAnnoConfig;

    private boolean enableCacheContext;

    private static final CacheInvokeConfig<?, ?> NO_CACHE_INSTANCE = new CacheInvokeConfig<>();

    public CacheInvokeConfig() {
        this.invalidateAnnoConfigs = new ArrayList<>();
    }

    @SuppressWarnings({"unchecked"})
    public static <K, V> CacheInvokeConfig<K, V>  getNoCacheInvokeConfigInstance() {
        return (CacheInvokeConfig<K, V>) NO_CACHE_INSTANCE;
    }

    /**
     * 判断是否有缓存配置
     */
    public boolean hasCacheConfig() {
        return cacheExtendAnnotationConfig != null || updateAnnoConfig != null ||
                (invalidateAnnoConfigs != null && !invalidateAnnoConfigs.isEmpty());
    }

    /**
     * 判断是否有失效配置
     */
    public boolean hasInvalidateConfig() {
        return invalidateAnnoConfigs != null && !invalidateAnnoConfigs.isEmpty();
    }

    /**
     * 添加失效配置
     */
    public void addInvalidateConfig(CacheInvalidateAnnotationConfig<K, V> config) {
        if (invalidateAnnoConfigs == null) {
            invalidateAnnoConfigs = new ArrayList<>();
        }
        invalidateAnnoConfigs.add(config);
    }
}
