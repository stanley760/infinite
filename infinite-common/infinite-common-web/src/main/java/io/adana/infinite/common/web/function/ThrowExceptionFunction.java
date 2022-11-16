package io.adana.infinite.common.web.function;

import io.adana.infinite.common.web.exception.ResultCode;

/**
 * @author sakura
 * @description: Exception functional interface.
 * @datetime 2022-11-16 9:29
 * @version: 1.0
 */
@FunctionalInterface
public interface ThrowExceptionFunction {

    /**
     * throw defined exception's message.
     *
     * @param resultCode interface {@link io.adana.infinite.common.web.exception.ResultCode}
     */
    void throwException(ResultCode resultCode);
}
