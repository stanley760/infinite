package io.adana.infinite.framework.cache.common.core.annotation;

import io.adana.infinite.framework.cache.common.core.cache.Cache;

import java.lang.reflect.Method;
import java.util.function.Function;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/06/16 23:54
 **/
public class CacheAnnotationConfig {
    private final String group;
    private final String name;
    private final String key;
    private final String condition;
    private final Function<Object, Boolean> conditionEvaluator;
    private final Function<Object, Object> keyEvaluator;
    private final Cache<?, ?> cache;
    private final Method defineMethod;

    protected CacheAnnotationConfig(Builder<?> builder) {
        this.group = builder.group;
        this.name = builder.name;
        this.key = builder.key;
        this.condition = builder.condition;
        this.conditionEvaluator = builder.conditionEvaluator;
        this.keyEvaluator = builder.keyEvaluator;
        this.cache = builder.cache;
        this.defineMethod = builder.defineMethod;
    }

    // 只保留getter，无setter
    public String getArea() {
        return group;
    }

    public String getName() {
        return name;
    }

    public String getKey() {
        return key;
    }

    public String getCondition() {
        return condition;
    }

    public Function<Object, Boolean> getConditionEvaluator() {
        return conditionEvaluator;
    }

    public Function<Object, Object> getKeyEvaluator() {
        return keyEvaluator;
    }

    public Cache<?, ?> getCache() {
        return cache;
    }

    public Method getDefineMethod() {
        return defineMethod;
    }

    public static class Builder<T extends Builder<T>> {
        private String group;
        private String name;
        private String key;
        private String condition;
        private Function<Object, Boolean> conditionEvaluator;
        private Function<Object, Object> keyEvaluator;
        private Cache<?, ?> cache;
        private Method defineMethod;

        public T group(String group) {
            this.group = group;
            return (T) this;
        }

        public T name(String name) {
            this.name = name;
            return (T) this;
        }

        public T key(String key) {
            this.key = key;
            return (T) this;
        }

        public T condition(String condition) {
            this.condition = condition;
            return (T) this;
        }

        public T conditionEvaluator(Function<Object, Boolean> evaluator) {
            this.conditionEvaluator = evaluator;
            return (T) this;
        }

        public T keyEvaluator(Function<Object, Object> evaluator) {
            this.keyEvaluator = evaluator;
            return (T) this;
        }

        public T cache(Cache<?, ?> cache) {
            this.cache = cache;
            return (T) this;
        }

        public T defineMethod(Method method) {
            this.defineMethod = method;
            return (T) this;
        }

        public CacheAnnotationConfig build() {
            return new CacheAnnotationConfig(this);
        }
    }
}
