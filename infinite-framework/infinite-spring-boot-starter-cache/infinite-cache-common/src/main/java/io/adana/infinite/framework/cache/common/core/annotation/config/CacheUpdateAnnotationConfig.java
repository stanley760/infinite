package io.adana.infinite.framework.cache.common.core.annotation.config;

import java.util.function.Function;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-18 16:22
 * @version: 1.0
 */
public class CacheUpdateAnnotationConfig<K, V> extends CacheAnnotationConfig<K, V>  {

    private String value;
    private boolean multi;

    private Function<Object, Object> valueEvaluator;

    public CacheUpdateAnnotationConfig() {
        super();
    }

    /**
     * 建造者模式创建配置
     */
    public static Builder<?, ?> newBuilder() {
        return new Builder<>();
    }

    // === Getters and Setters ===

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public Function<Object, Object> getValueEvaluator() {
        return valueEvaluator;
    }

    public void setValueEvaluator(Function<Object, Object> valueEvaluator) {
        this.valueEvaluator = valueEvaluator;
    }

    public boolean isMulti() {
        return multi;
    }

    public void setMulti(boolean multi) {
        this.multi = multi;
    }

    /**
     * 建造者类
     */
    public static class Builder<K, V> {
        private final CacheUpdateAnnotationConfig<K, V> config;

        private Builder() {
            this.config = new CacheUpdateAnnotationConfig<>();
        }

        public Builder<K, V> group(String group) {
            config.setGroup(group);
            return this;
        }

        public Builder<K, V> name(String name) {
            config.setName(name);
            return this;
        }

        public Builder<K, V> key(String key) {
            config.setKey(key);
            return this;
        }

        public Builder<K, V> condition(String condition) {
            config.setCondition(condition);
            return this;
        }

        public Builder<K, V> value(String value) {
            config.setValue(value);
            return this;
        }

        public Builder<K, V> multi(boolean multi) {
            config.setMulti(multi);
            return this;
        }

        public Builder<K, V> valueEvaluator(Function<Object, Object> valueEvaluator) {
            config.setValueEvaluator(valueEvaluator);
            return this;
        }

        public CacheUpdateAnnotationConfig<K, V> build() {
            return config;
        }
    }
}
