package io.adana.infinite.framework.cache.common.core.support.config;

import io.adana.infinite.framework.cache.common.core.annotation.CacheType;
import io.adana.infinite.framework.cache.common.core.domain.enums.RefreshPolicy;
import lombok.Getter;

import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/06/16 23:56
 **/
@Getter
public class CacheExtendAnnotationConfig<K, V> extends CacheAnnotationConfig<K, V> {
    // 只保留getter，无setter
    private final boolean enabled;
    private final TimeUnit timeUnit;
    private final long expire;
    private final long localExpire;
    private final CacheType cacheType;
    private final boolean syncLocal;
    private final int localLimit;
    private final boolean cacheNullValue;
    private final String serialPolicy;
    private final String keyConvertor;
    private final String postCondition;
    private final Function<Object, Boolean> postConditionEvaluator;
    private final RefreshPolicy refreshPolicy;
    private final PenetrationProtectConfig penetrationProtectConfig;

    private CacheExtendAnnotationConfig(Builder<K, V> builder) {
        super(builder);
        this.enabled = builder.enabled;
        this.timeUnit = builder.timeUnit;
        this.expire = builder.expire;
        this.localExpire = builder.localExpire;
        this.cacheType = builder.cacheType;
        this.syncLocal = builder.syncLocal;
        this.localLimit = builder.localLimit;
        this.cacheNullValue = builder.cacheNullValue;
        this.serialPolicy = builder.serialPolicy;
        this.keyConvertor = builder.keyConvertor;
        this.postCondition = builder.postCondition;
        this.postConditionEvaluator = builder.postConditionEvaluator;
        this.refreshPolicy = builder.refreshPolicy;
        this.penetrationProtectConfig = builder.penetrationProtectConfig;
    }

    public static class Builder<K, V> extends CacheAnnotationConfig.Builder<K, V, Builder<K, V>> {
        private boolean enabled;
        private TimeUnit timeUnit;
        private long expire;
        private long localExpire;
        private CacheType cacheType;
        private boolean syncLocal;
        private int localLimit;
        private boolean cacheNullValue;
        private String serialPolicy;
        private String keyConvertor;
        private String postCondition;
        private Function<Object, Boolean> postConditionEvaluator;
        private RefreshPolicy refreshPolicy;
        private PenetrationProtectConfig penetrationProtectConfig;

        public Builder<K, V> enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder<K, V> timeUnit(TimeUnit timeUnit) {
            this.timeUnit = timeUnit;
            return this;
        }

        public Builder<K, V> expire(long expire) {
            this.expire = expire;
            return this;
        }

        public Builder<K, V> localExpire(long localExpire) {
            this.localExpire = localExpire;
            return this;
        }

        public Builder<K, V> cacheType(CacheType cacheType) {
            this.cacheType = cacheType;
            return this;
        }

        public Builder<K, V> syncLocal(boolean syncLocal) {
            this.syncLocal = syncLocal;
            return this;
        }

        public Builder<K, V> localLimit(int localLimit) {
            this.localLimit = localLimit;
            return this;
        }

        public Builder<K, V> cacheNullValue(boolean cacheNullValue) {
            this.cacheNullValue = cacheNullValue;
            return this;
        }

        public Builder<K, V> serialPolicy(String serialPolicy) {
            this.serialPolicy = serialPolicy;
            return this;
        }

        public Builder<K, V> keyConvertor(String keyConvertor) {
            this.keyConvertor = keyConvertor;
            return this;
        }

        public Builder<K, V> postCondition(String postCondition) {
            this.postCondition = postCondition;
            return this;
        }

        public Builder<K, V> postConditionEvaluator(Function<Object, Boolean> evaluator) {
            this.postConditionEvaluator = evaluator;
            return this;
        }

        public Builder<K, V> refreshPolicy(RefreshPolicy refreshPolicy) {
            this.refreshPolicy = refreshPolicy;
            return this;
        }

        public Builder<K, V> penetrationProtectConfig(PenetrationProtectConfig config) {
            this.penetrationProtectConfig = config;
            return this;
        }

        @Override
        public CacheExtendAnnotationConfig<K, V> build() {
            return new CacheExtendAnnotationConfig<>(this);
        }
    }
}
