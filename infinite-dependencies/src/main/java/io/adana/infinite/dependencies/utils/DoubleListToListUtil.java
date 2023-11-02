package io.adana.infinite.dependencies.utils;

import java.util.*;
import java.util.function.Function;

/**
 * @description convert double layout of list to a list with each one field.
 * @author stanley
 * @date 2023/10/31 23:18
 * @version v1.0
 **/
public class DoubleListToListUtil {

    private DoubleListToListUtil() {
    }

    @SuppressWarnings("unchecked")
    public static <T, U> List<T> getAllLists(List<T> list, Function<? super T, ? extends U> fieldFunc) {
        Objects.requireNonNull(fieldFunc);
        List<T> result = new ArrayList<>(list);

        Deque<List<T>> stack = new ArrayDeque<>();
        stack.push(list);
        while (!stack.isEmpty()) {
            List<T> currentList = stack.pop();

            for (T obj : currentList) {

                List<U> childrens = (List<U>) fieldFunc.apply((obj));
                if (childrens != null && !childrens.isEmpty()) {
                    stack.push((List<T>) childrens);
                    result.addAll((List<T>) childrens);
                }
            }
        }

        return result;
    }
}
