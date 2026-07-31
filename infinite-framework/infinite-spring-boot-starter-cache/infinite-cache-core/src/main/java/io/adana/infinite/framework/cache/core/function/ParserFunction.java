package io.adana.infinite.framework.cache.core.function;

import java.util.function.Function;

/**
 * @author stanley
 * @date 2025-06-10 17:03
 * @version 1.0
 */
public record ParserFunction<T, R>(String value) implements Function<T, R> {

    @Override
    public R apply(T t) {
        throw new UnsupportedOperationException();
    }
}
