package io.adana.infinite.framework.cache.common.core.support.parser;

import java.util.function.Function;

/**
 * @author sakura
 */
public interface KeyConvertorParser {
    Function<Object, Object> parseKeyConvertor(String convertor);
}
