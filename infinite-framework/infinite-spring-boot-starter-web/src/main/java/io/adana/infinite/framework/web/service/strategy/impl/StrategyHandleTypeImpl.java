package io.adana.infinite.framework.web.service.strategy.impl;

import io.adana.infinite.framework.web.annotation.StrategyHandleType;
import java.lang.annotation.Annotation;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.reflections.Reflections;

/**
 * @author ywb
 * @description:
 * @date 2025-02-27 17:22
 * @version 1.0
 */
@SuppressWarnings("ClassExplicitlyAnnotation")
public class StrategyHandleTypeImpl implements StrategyHandleType {

    private final String value;

    public StrategyHandleTypeImpl(String value) {
        this.value = value;
    }

    @Override
    public int hashCode() {
        AtomicInteger hashCode = new AtomicInteger();
        hashCode.addAndGet((127 * "type".hashCode()) ^ value.hashCode());
        Reflections reflections = new Reflections("io.adana.infinite");
        Set<Class<?>> annotations = reflections.getTypesAnnotatedWith(StrategyHandleType.class);
        annotations.stream()
                .filter(a -> a.getSimpleName().equals(value))
                .findFirst()
                .ifPresent(v -> hashCode.addAndGet((127 * "source".hashCode()) ^ v.hashCode()));

        return hashCode.get();
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof StrategyHandleType other)) {
            return false;
        }
        Reflections reflections = new Reflections("io.adana.infinite");
        Set<Class<?>> types = reflections.getTypesAnnotatedWith(StrategyHandleType.class);
        Optional<Class<?>> first =
                types.stream().filter(a -> a.getName().equals(value)).findFirst();
        if (first.isPresent()) {
            Class<?> source = first.get();
            return value.equals(other.value()) && source.getName().equals(other.value());
        }
        return false;
    }

    @Override
    public Class<? extends Annotation> annotationType() {
        return StrategyHandleType.class;
    }

    @Override
    public String value() {
        return value;
    }
}
