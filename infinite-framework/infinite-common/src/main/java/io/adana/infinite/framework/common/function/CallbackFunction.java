package io.adana.infinite.framework.common.function;

import java.util.function.Function;

/**
 * @author sakura
 * @description: the class is different from the class ConditionalFunction which returns values and
 *     uses the functionalInterface Function as the parameter.
 * @date 2022-11-16 11:11
 * @version 1.0
 */
@FunctionalInterface
public interface CallbackFunction<T, R> {

    /**
     * the method return the result with a generic which using the function as parameters.
     *
     * @param trueFunc the function which result is true.
     * @param falseFunc the function which result is false.
     * @return {@link R}
     */
    R callback(
            Function<? super T, ? extends R> trueFunc, Function<? super T, ? extends R> falseFunc);
}
