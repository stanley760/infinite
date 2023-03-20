package io.adana.infinite.common.dependencies.function;

/**
 * @author sakura
 * @description:
 * @datetime 2022-11-16 10:45
 * @version: 1.0
 */
@FunctionalInterface
public interface ConditionalFunction {

    /**
     * handle by the expression's result which is true or false.
     *
     * @param trueCondition the expression by the result is true.
     * @param falseCondition the expression by the result is false.
     */
    void handle(Runnable trueCondition, Runnable falseCondition);
}
