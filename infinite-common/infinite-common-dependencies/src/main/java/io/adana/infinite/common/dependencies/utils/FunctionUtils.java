package io.adana.infinite.common.dependencies.utils;

import io.adana.infinite.common.dependencies.function.CallbackFunction;
import io.adana.infinite.common.dependencies.function.ConditionalFunction;
import io.adana.infinite.common.dependencies.function.ReverseConditionalFunction;
import io.adana.infinite.common.dependencies.function.RightConditionalFunction;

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
     * @return  {@link ConditionalFunction}
     */
    public static ConditionalFunction run(Boolean expression) {
        return (trueCondition, falseCondition) -> {
            if (Boolean.TRUE.equals(expression)) {
                trueCondition.run();
            } else {
                falseCondition.run();
            }
        };
    }

    /**
     * call the body which the expression is true.
     *
     * @param expression the expression is true.
     * @return {@link RightConditionalFunction}
     */
    public static RightConditionalFunction right(Boolean expression) {
        return trueCondition -> {
            if (Boolean.TRUE.equals(expression)) {
                trueCondition.run();
            }
        };
    }

    /**
     * call the body which the expression is false.
     *
     * @param expression the expression is false.
     * @return {@link ReverseConditionalFunction}
     */
    public static ReverseConditionalFunction mistake(Boolean expression) {
        return falseCondition -> {
            if (Boolean.FALSE.equals(expression)) {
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
