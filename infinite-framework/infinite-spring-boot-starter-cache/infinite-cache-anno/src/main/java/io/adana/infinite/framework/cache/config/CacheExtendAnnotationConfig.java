package io.adana.infinite.framework.cache.config;

import io.adana.infinite.framework.cache.core.domain.enums.CacheType;
import io.adana.infinite.framework.cache.core.domain.enums.RefreshPolicy;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import lombok.Getter;
import lombok.Setter;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/06/16 23:56
 */
@Getter
@Setter
public class CacheExtendAnnotationConfig<K, V> extends CacheAnnotationConfig<K, V> {

    // volatile：P2 运行时启用/禁用覆盖由管理线程写入、业务线程读取
    private volatile boolean enabled;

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
