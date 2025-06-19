package io.adana.infinite.framework.cache.common.core.annotation.config;

import io.adana.infinite.framework.cache.common.core.support.Cache;
import lombok.Getter;
import lombok.Setter;

import java.lang.reflect.Method;
import java.util.function.Function;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/06/16 23:54
 **/
@Getter
@Setter
public class CacheAnnotationConfig<K, V> {
    private  String group;
    private  String name;
    private  String key;
    private  String condition;
    private  Function<Object, Boolean> conditionEvaluator;
    private  Function<Object, Object> keyEvaluator;
    private  Cache<K, V> cache;
    private  Method defineMethod;

}
