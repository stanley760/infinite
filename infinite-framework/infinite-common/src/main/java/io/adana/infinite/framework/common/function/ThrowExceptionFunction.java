package io.adana.infinite.framework.common.function;


import io.adana.infinite.framework.common.exception.ResultCode;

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
     * @param resultCode interface {@link ResultCode}
     */
    void throwException(ResultCode resultCode);
}
