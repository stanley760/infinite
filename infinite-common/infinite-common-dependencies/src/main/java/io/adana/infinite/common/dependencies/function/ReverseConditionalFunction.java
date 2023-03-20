package io.adana.infinite.common.dependencies.function;

/**
 * @author sakura
 * @description on the condition of the expression is false.
 * @date 2023-03-20 14:16
 */
public interface ReverseConditionalFunction {

    /**
     * call the body of the expression is false.
     *
     * @param falseCondition the expression is false.
     */
    void handle(Runnable falseCondition);
}
