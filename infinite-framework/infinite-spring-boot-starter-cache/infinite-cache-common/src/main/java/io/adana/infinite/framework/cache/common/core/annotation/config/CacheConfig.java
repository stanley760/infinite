package io.adana.infinite.framework.cache.common.core.annotation.config;

import io.adana.infinite.framework.cache.common.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.common.core.domain.enums.RefreshPolicy;
import io.adana.infinite.framework.cache.common.core.exception.CacheException;
import io.adana.infinite.framework.cache.common.core.function.CacheLoader;
import io.adana.infinite.framework.cache.common.core.function.CacheMonitor;
import lombok.Getter;
import lombok.Setter;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-20 16:08
 * @version: 1.0
 */
@Setter
@Getter
public class CacheConfig<K, V> implements Cloneable {

    private Long expireAfterWriteIn = CacheConstant.DEFAULT_EXPIRE * 1000L;

    private Long expireAfterAccessIn = 0L;

    private Function<K, Object> keyConvertor;

    private CacheLoader<K, V> loader;

    private List<CacheMonitor<K, V>> monitors = new ArrayList<>();

    private Boolean cacheNullValue = false;

    private RefreshPolicy refreshPolicy;
    // 释放锁重试次数
    private int tryLockUnlockCount = 2;
    // 调查次数
    private int tryLockInquiryCount = 1;
    // 加锁重试次数
    private int tryLockLockCount = 2;

    private long tryLockBackoffTime = 3000; // milliseconds

    private boolean cachePenetrationProtect = false;

    private Duration penetrationProtectTimeout = null;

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
    @SuppressWarnings("rawtypes")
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
