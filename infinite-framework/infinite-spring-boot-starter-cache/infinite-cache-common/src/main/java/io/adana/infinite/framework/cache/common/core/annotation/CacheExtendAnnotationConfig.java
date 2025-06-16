package io.adana.infinite.framework.cache.common.core.annotation;

import io.adana.infinite.framework.cache.common.core.domain.enums.RefreshPolicy;

import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/06/16 23:56
 **/
public class CacheExtendAnnotationConfig extends CacheAnnotationConfig {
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

    private CacheExtendAnnotationConfig(Builder builder) {
        super(builder); // 传递父类builder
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

    // 只保留getter，无setter
    public boolean isEnabled() {
        return enabled;
    }

    public TimeUnit getTimeUnit() {
        return timeUnit;
    }

    public long getExpire() {
        return expire;
    }

    public long getLocalExpire() {
        return localExpire;
    }

    public CacheType getCacheType() {
        return cacheType;
    }

    public boolean isSyncLocal() {
        return syncLocal;
    }

    public int getLocalLimit() {
        return localLimit;
    }

    public boolean isCacheNullValue() {
        return cacheNullValue;
    }

    public String getSerialPolicy() {
        return serialPolicy;
    }

    public String getKeyConvertor() {
        return keyConvertor;
    }

    public String getPostCondition() {
        return postCondition;
    }

    public Function<Object, Boolean> getPostConditionEvaluator() {
        return postConditionEvaluator;
    }

    public RefreshPolicy getRefreshPolicy() {
        return refreshPolicy;
    }

    public PenetrationProtectConfig getPenetrationProtectConfig() {
        return penetrationProtectConfig;
    }

    public static class Builder extends CacheAnnotationConfig.Builder<Builder> {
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

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder timeUnit(TimeUnit timeUnit) {
            this.timeUnit = timeUnit;
            return this;
        }

        public Builder expire(long expire) {
            this.expire = expire;
            return this;
        }

        public Builder localExpire(long localExpire) {
            this.localExpire = localExpire;
            return this;
        }

        public Builder cacheType(CacheType cacheType) {
            this.cacheType = cacheType;
            return this;
        }

        public Builder syncLocal(boolean syncLocal) {
            this.syncLocal = syncLocal;
            return this;
        }

        public Builder localLimit(int localLimit) {
            this.localLimit = localLimit;
            return this;
        }

        public Builder cacheNullValue(boolean cacheNullValue) {
            this.cacheNullValue = cacheNullValue;
            return this;
        }

        public Builder serialPolicy(String serialPolicy) {
            this.serialPolicy = serialPolicy;
            return this;
        }

        public Builder keyConvertor(String keyConvertor) {
            this.keyConvertor = keyConvertor;
            return this;
        }

        public Builder postCondition(String postCondition) {
            this.postCondition = postCondition;
            return this;
        }

        public Builder postConditionEvaluator(Function<Object, Boolean> evaluator) {
            this.postConditionEvaluator = evaluator;
            return this;
        }

        public Builder refreshPolicy(RefreshPolicy refreshPolicy) {
            this.refreshPolicy = refreshPolicy;
            return this;
        }

        public Builder penetrationProtectConfig(PenetrationProtectConfig config) {
            this.penetrationProtectConfig = config;
            return this;
        }

        @Override
        public CacheExtendAnnotationConfig build() {
            return new CacheExtendAnnotationConfig(this);
        }
    }
}
