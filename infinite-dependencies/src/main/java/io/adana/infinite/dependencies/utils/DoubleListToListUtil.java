package io.adana.infinite.dependencies.utils;

import java.lang.reflect.Modifier;
import java.util.*;
import java.util.function.Function;

import org.springframework.util.ReflectionUtils;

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
    public static <T, R, U> List<T> getAllLists(List<T> list, Function<? super R, ? extends U> fieldFunc) {
        Objects.requireNonNull(fieldFunc);
        List<T> result = new ArrayList<>(list);

        Deque<List<T>> stack = new ArrayDeque<>();
        stack.push(list);
        while (!stack.isEmpty()) {
            List<T> currentList = stack.pop();

            for (T obj : currentList) {
                // todo

                ReflectionUtils.doWithFields(obj.getClass(), field -> {


                    // 反射获取所有字段为list类型的push到deque中
                    if (List.class.isAssignableFrom(field.getType())) {
                        // 设置字段可访问
                        field.setAccessible(Modifier.isPrivate(field.getModifiers()));
                        List<?> childrens = (List<?>) field.get(obj);
                        if (childrens != null && !childrens.isEmpty()) {
                            stack.push((List<T>) childrens);
                            result.addAll((List<T>) childrens);
                        }
                    }
                });
            }
        }

        return result;
    }
}
