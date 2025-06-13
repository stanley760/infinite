package io.adana.infinite.framework.cache.common.core.function;

import java.util.function.Function;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-10 17:03
 * @version: 1.0
 */
public record ParserFunction<Object>(String value) implements Function<Object, Object> {

    @Override
    public Object apply(Object t) {
        throw new UnsupportedOperationException();
    }
}