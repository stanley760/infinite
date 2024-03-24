package io.adana.infinite.framework.common.utils.bean;

@FunctionalInterface
public interface ConvertCallbackFunc<S, T> {

    /**
     * the callback function
     *
     * @param t the type of source
     * @param s the type of target
     */
    void callback(S t, T s);
}
