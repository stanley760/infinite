package io.adana.infinite.framework.common.utils.collection;

import io.adana.infinite.framework.common.utils.CommonUtil;
import java.util.Collection;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * @author sakura
 * @description:
 * @date 2023-03-02 17:14
 * @version 1.0
 */
@SuppressWarnings("unchecked")
public class CollectionOptional<E> {

    private static final CollectionOptional<?> EMPTY = new CollectionOptional<>();
    private final Collection<E> value;

    private CollectionOptional() {
        this.value = null;
    }

    private CollectionOptional(Collection<E> value) {
        CommonUtil.requireCollectionNonEmpty(value, "the collecion contains no elements.");
        this.value = value;
    }

    /**
     * Validate the params be or not be null which type is collection.
     *
     * @param iter the value to be present, which must be non-null
     * @param <E> the class of the value
     * @return {@link Collection}
     */
    public static <E> CollectionOptional<E> of(Collection<E> iter) {
        return new CollectionOptional<>(iter);
    }

    /**
     * Returns an {@code CollectionOptional} describing the specified value, if non-null, otherwise
     * returns an empty collection{@code CollectionOptional}.
     *
     * @param iter the possibly-null value to describe
     * @param <E> the class of the value
     * @return an {@code CollectionOptional} with a present value if the specified value
     */
    public static <E> CollectionOptional<E> ofNullable(Collection<E> iter) {
        return iter == null ? empty() : of(iter);
    }

    /**
     * return an empty instance.
     *
     * @param <T> type of the non-existent value
     * @return an empty {@link Iterator}
     */
    public static <T> CollectionOptional<T> empty() {
        CollectionOptional<T> empty = (CollectionOptional<T>) EMPTY;
        return empty;
    }

    public Collection<E> get() {
        if (value == null) {
            throw new NoSuchElementException("the collection is null");
        }
        return value;
    }

    public boolean isPresent() {
        return value != null;
    }

    public void ifPresent(Consumer<? super Collection<E>> consumer) {
        if (isPresent()) {
            consumer.accept(value);
        }
    }

    public Collection<E> orElse(Collection<E> other) {
        return isPresent() ? value : other;
    }

    public Collection<E> orElseGet(Supplier<? extends Collection<E>> other) {
        return isPresent() ? value : other.get();
    }

    public <X extends Throwable> Collection<E> orElseThrow(Supplier<? extends X> exceptionSupplier)
            throws X {
        if (isPresent()) {
            return value;
        } else {
            throw exceptionSupplier.get();
        }
    }

    public CollectionOptional<E> filter(Predicate<? super Collection<E>> predicate) {
        Objects.requireNonNull(predicate);
        if (isPresent()) {
            return predicate.test(value) ? this : empty();
        }
        return this;
    }

    public <S> CollectionOptional<S> map(
            Function<? super Collection<E>, ? extends Collection<S>> mapper) {
        Objects.requireNonNull(mapper);
        return isPresent() ? CollectionOptional.ofNullable(mapper.apply(value)) : empty();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        CollectionOptional<?> that = (CollectionOptional<?>) o;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return value != null
                ? "CollectionOptional{" + "value=" + value + '}'
                : "CollectionOptional.EMPTY";
    }
}
