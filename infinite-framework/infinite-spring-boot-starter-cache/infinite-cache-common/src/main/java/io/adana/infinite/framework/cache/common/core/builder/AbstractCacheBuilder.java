package io.adana.infinite.framework.cache.common.core.builder;

import io.adana.infinite.framework.cache.common.core.domain.enums.RefreshPolicy;
import io.adana.infinite.framework.cache.common.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.common.core.function.CacheLoader;
import io.adana.infinite.framework.cache.common.core.function.CacheMonitor;
import io.adana.infinite.framework.cache.common.core.support.Cache;
import io.adana.infinite.framework.cache.common.core.support.LoadingCache;
import io.adana.infinite.framework.cache.common.core.support.RefreshCache;
import io.adana.infinite.framework.cache.common.core.annotation.config.CacheConfig;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-20 17:16
 * @version: 1.0
 */
@SuppressWarnings({"unchecked", "rawtypes", "unused"})
public abstract class AbstractCacheBuilder<T extends CacheBuilder<T>>
        implements CacheBuilder<T>, Cloneable {

    protected CacheConfig config;

    private Function<CacheConfig, Cache> buildFunc;

    public abstract <K, V> CacheConfig<K, V> getConfig();

    @Override
    public final <K, V>  Cache<K, V> buildCache() {
        if (buildFunc == null) {
            throw new CacheConfigException("no buildFunc");
        }
        beforeBuild();
        CacheConfig<K, V> c = getConfig().clone();
        Cache<K, V> cache = buildFunc.apply(c);
        if (c.getLoader() != null) {
            if (c.getRefreshPolicy() == null) {
                cache = new LoadingCache<>(cache);
            } else {
                cache = new RefreshCache<>(cache);
            }
        }
        return cache;
    }

    protected void beforeBuild() {
    }

    @SuppressWarnings("unchecked")
    protected T self() {
        return (T) this;
    }

    @Override
    public  T buildFunc(Function<CacheConfig, Cache> buildFunc) {
        this.buildFunc = buildFunc;
        return self();
    }

    @Override
    @SuppressWarnings("rawtypes")
    public Object clone() {
        try {
            AbstractCacheBuilder clone = (AbstractCacheBuilder) super.clone();
            clone.config = getConfig().clone();
            return clone;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError();
        }
    }

    public T keyConvertor(Function<Object, Object> keyConvertor) {
        getConfig().setKeyConvertor(keyConvertor);
        return self();
    }

    public void setKeyConvertor(Function<Object, Object> keyConvertor) {
        getConfig().setKeyConvertor(keyConvertor);
    }

    public T expireAfterAccess(long defaultExpire, TimeUnit timeUnit) {
        getConfig().setExpireAfterAccessIn(timeUnit.toMillis(defaultExpire));
        return self();
    }

    public void setExpireAfterAccessIn(long expireAfterAccessInMillis) {
        getConfig().setExpireAfterAccessIn(expireAfterAccessInMillis);
    }

    public T expireAfterWrite(long defaultExpire, TimeUnit timeUnit) {
        getConfig().setExpireAfterWriteIn(timeUnit.toMillis(defaultExpire));
        return self();
    }

    public void setExpireAfterWriteIn(long expireAfterWriteInMillis) {
        getConfig().setExpireAfterWriteIn(expireAfterWriteInMillis);
    }

    public T addMonitor(CacheMonitor monitor) {
        getConfig().getMonitors().add(monitor);
        return self();
    }

    public  void setMonitors(List<CacheMonitor<Object, Object>> monitors) {
        getConfig().setMonitors(monitors);
    }

    public T cacheNullValue(boolean cacheNullValue) {
        getConfig().setCacheNullValue(cacheNullValue);
        return self();
    }

    public void setCacheNullValue(boolean cacheNullValue) {
        getConfig().setCacheNullValue(cacheNullValue);
    }

    public <K, V> T loader(CacheLoader loader) {
        getConfig().setLoader(loader);
        return self();
    }

    public <K, V> void setLoader(CacheLoader loader) {
        getConfig().setLoader(loader);
    }

    public T refreshPolicy(RefreshPolicy refreshPolicy) {
        getConfig().setRefreshPolicy(refreshPolicy);
        return self();
    }

    public void setRefreshPolicy(RefreshPolicy refreshPolicy) {
        getConfig().setRefreshPolicy(refreshPolicy);
    }

    public T cachePenetrateProtect(boolean cachePenetrateProtect) {
        getConfig().setCachePenetrationProtect(cachePenetrateProtect);
        return self();
    }

    public void setCachePenetrateProtect(boolean cachePenetrateProtect) {
        getConfig().setCachePenetrationProtect(cachePenetrateProtect);
    }
}
