package io.adana.infinite.framework.cache.common.core.cache.support.parser;

import java.util.function.Function;

public interface KeyConvertorParser {
    Function<Object, Object> parseKeyConvertor(String convertor);
}
