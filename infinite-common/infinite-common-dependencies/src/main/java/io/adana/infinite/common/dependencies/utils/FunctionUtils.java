package io.adana.infinite.common.dependencies.utils;

import io.adana.infinite.common.dependencies.function.CallbackFunction;
import io.adana.infinite.common.dependencies.function.ConditonalFunction;

/**
 * TODO 功能待完善
 * @author sakura
 * @description: the class of using functionalInterface.
 * @datetime 2022-11-16 11:06
 * @version: 1.0
 */
public class FunctionUtils {

    private FunctionUtils() {

    }

    /**
     * the defined body which don't need input arguments and out arguments.
     *
     * @param expression   the expression which result is boolean.
     * @return  {@link ConditonalFunction}
     */
    public static ConditonalFunction run(Boolean expression) {
        return (trueCondition, falseCondition) -> {
            if (Boolean.TRUE.equals(expression)) {
                trueCondition.run();
            } else {
                falseCondition.run();
            }
        };
    }

    /**
     *  the function return an output argument with an input argument
     *  throught processing in a bool condition.
     *
     * @param expression  the expression which is boolean
     * @param parameter   the input argument.
     * @return  {@link CallbackFunction}
     * @param <T>   the type of input argument.
     * @param <R>   the type of output argument.
     */
    public static <T,R> CallbackFunction<T, R> apply(Boolean expression, T parameter) {
        return  (trueFunc, falseFunc) -> {
            if (Boolean.TRUE.equals(expression)) {
                return trueFunc.apply(parameter);
            } else {
                return falseFunc.apply(parameter);
            }
        };
    }

}
