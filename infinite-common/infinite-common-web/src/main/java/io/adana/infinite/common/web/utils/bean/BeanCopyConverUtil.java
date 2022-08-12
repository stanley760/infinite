package io.adana.infinite.common.web.utils.bean;

import io.adana.infinite.common.web.utils.CommonUtil;
import org.springframework.beans.BeanUtils;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * @description the function of which is used for Copyed Value in two different Objects.
 *
 * @author sakura
 * @date 2022-08-12 15:00
 */
public class BeanCopyConverUtil extends BeanUtils {

    /**
     * convert to object with no callback method.
     *
     * @param source the type of source.
     * @param target the type of target.
     * @param <S>    the data type of source.
     * @param <T>    the data type of target.
     * @return {@link T}
     */
    public static <S, T> T convertTo(S source, Supplier<T> target) {
        return convertObj(source, target, null);
    }

    /**
     * convert to a list with no callback method.
     *
     * @param sources the type of source.
     * @param target  the type of target.
     * @param <S>     the data type of source.
     * @param <T>     the data type of target.
     * @return {@link java.util.List<T>}
     */
    public static <S, T> List<T> convertListTo(List<S> sources, Supplier<T> target) {
        return covertListObj(sources, target, null);
    }

    /**
     * covert to the related Object.
     *
     * @param source   the type of source.
     * @param target   the type of target.
     * @param callback the callback method.
     * @param <S>      the data type of source.
     * @param <T>      the data type of target.
     * @return {@link T}
     */
    public static <S, T> T convertObj(S source, Supplier<T> target, ConvertCallbackFunc<S, T> callback) {
        Objects.requireNonNull(source, "source object must not be null");
        Objects.requireNonNull(target, "target object must not be null");

        T targetObj = target.get();
        copyProperties(source, targetObj);

        if (callback != null) {
            callback.callback(source, targetObj);
        }
        return targetObj;
    }

    /**
     * convert to the list.
     *
     * @param sources      the list source.
     * @param target       the type of target
     * @param callbackFunc the callback method
     * @param <S>          the data type of source.
     * @param <T>          the data type of target.
     * @return {@link java.util.List<T>}
     */
    public static <S, T> List<T> covertListObj(List<S> sources, Supplier<T> target, ConvertCallbackFunc<S, T> callbackFunc) {
        CommonUtil.requireCollectionNonEmpty(sources, "Source must not be null or empty");
        Objects.requireNonNull(target, "target must not be null");

        List<T> copyList = new CopyOnWriteArrayList<>();
        for (S source : sources) {
            T targetObj = target.get();
            copyProperties(source, targetObj);
            if (callbackFunc != null) {
                callbackFunc.callback(source, targetObj);
            }
            copyList.add(targetObj);
        }
        return copyList;
    }
}
