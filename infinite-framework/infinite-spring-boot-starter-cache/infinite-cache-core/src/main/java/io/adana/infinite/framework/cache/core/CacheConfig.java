package io.adana.infinite.framework.cache.core;

import io.adana.infinite.framework.cache.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.core.domain.enums.RefreshPolicy;
import io.adana.infinite.framework.cache.core.exception.CacheException;
import io.adana.infinite.framework.cache.core.function.CacheLoader;
import io.adana.infinite.framework.cache.core.function.CacheMonitor;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import lombok.Getter;
import lombok.Setter;

/**
 * @author stanley
 * @date 2025-05-20 16:08
 * @version 1.0
 */
@Setter
@Getter
public class CacheConfig<K, V> implements Cloneable {

    // volatile：P2 运行时参数覆盖由管理线程写入、业务线程读取，保证可见性
    private volatile Long expireAfterWriteIn = CacheConstant.DEFAULT_EXPIRE * 1000L;

    private Long expireAfterAccessIn = 0L;

    private Function<K, Object> keyConvertor;

    private CacheLoader<K, V> loader;

    private List<CacheMonitor<K, V>> monitors = new ArrayList<>();

    private volatile Boolean cacheNullValue = false;

    private RefreshPolicy refreshPolicy;
    // 释放锁重试次数
    private int tryLockUnlockCount = 2;
    // 调查次数
    private int tryLockInquiryCount = 1;
    // 加锁重试次数
    private int tryLockLockCount = 2;
    // milliseconds
    private long tryLockBackoffTime = 3000;

    private volatile boolean cachePenetrationProtect = false;

    private volatile Duration penetrationProtectTimeout = null;

    public boolean isExpireAfterWrite() {
        return expireAfterWriteIn > 0;
    }

    public boolean isExpireAfterAccess() {
        return expireAfterAccessIn > 0;
    }

    public boolean isCacheNullValue() {
        return cacheNullValue;
    }

    @Override
    @SuppressWarnings({"rawtypes"})
    public CacheConfig clone() {
        try {
            CacheConfig copy = (CacheConfig) super.clone();
            if (monitors != null) {
                copy.monitors = new ArrayList<>(this.monitors);
            }
            if (refreshPolicy != null) {
                copy.refreshPolicy = this.refreshPolicy.clone();
            }
            return copy;
        } catch (CloneNotSupportedException e) {
            throw new CacheException(e);
        }
    }
}
