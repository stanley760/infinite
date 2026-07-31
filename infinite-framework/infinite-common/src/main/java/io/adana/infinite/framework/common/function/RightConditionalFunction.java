package io.adana.infinite.framework.common.function;

/**
 * handle the condition with the expression is true.
 *
 * @author sakura
 * @date 2023-03-20 11：48
 */
@FunctionalInterface
public interface RightConditionalFunction {

    /**
     * deal the body within the result is true
     *
     * @param trueCondition the expression's result.
     */
    void handle(Runnable trueCondition);
}
