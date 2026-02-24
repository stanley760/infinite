package io.adana.infinite.framework.cache.common.core.function;

import java.util.function.Function;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-13 17:45
 * @version: 1.0
 */
public interface EncoderParser {
    Function<Object, byte[]> parseEncoder(String valueEncoder);
    Function<byte[], Object> parseDecoder(String valueDecoder);
}