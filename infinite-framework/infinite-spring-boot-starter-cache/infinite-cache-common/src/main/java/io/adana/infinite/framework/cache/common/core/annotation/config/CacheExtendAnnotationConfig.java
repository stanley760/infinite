package io.adana.infinite.framework.cache.common.core.annotation.config;

import io.adana.infinite.framework.cache.common.core.annotation.CacheType;
import io.adana.infinite.framework.cache.common.core.domain.enums.RefreshPolicy;
import lombok.Getter;
import lombok.Setter;

import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/06/16 23:56
 **/
@Getter
@Setter
public class CacheExtendAnnotationConfig<K, V> extends CacheAnnotationConfig<K, V> {
    // 只保留getter，无setter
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
}
