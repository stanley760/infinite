package io.adana.infinite.framework.cache.core.builder;


import io.adana.infinite.framework.cache.core.embedded.CaffeineCache;
import io.adana.infinite.framework.cache.core.embedded.EmbeddedCacheConfig;

/**
 * @author ywb
 * @description:
 * @datetime 2025-05-21 9:45
 * @version: 1.0
 */
@SuppressWarnings({"rawtypes", "unchecked" })
public class EmbeddedCacheBuilder extends AbstractCacheBuilder<EmbeddedCacheBuilder>{
    @Override
    public <K, V> EmbeddedCacheConfig<K, V> getConfig() {
        if (config == null) {
            config = new EmbeddedCacheConfig<>();
        }
        return (EmbeddedCacheConfig) config;
    }

    public EmbeddedCacheBuilder limit(int limit) {
        getConfig().setLimit(limit);
        return self();
    }

    public void setLimit(int limit){
        getConfig().setLimit(limit);
    }

// todo 需要实现其他缓存类型
//    public EmbeddedCacheBuilder withCaffeine() {
//        return buildFunc((c) -> new CaffeineCache((EmbeddedCacheConfig) c));
//    }
//
//    public EmbeddedCacheBuilder withLinkedHashMap() {
//        return buildFunc((c) -> new LinkedHashMapCache((EmbeddedCacheConfig) c));
//    }
}
