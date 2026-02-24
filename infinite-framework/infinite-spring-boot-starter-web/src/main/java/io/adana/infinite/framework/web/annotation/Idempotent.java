package io.adana.infinite.framework.web.annotation;

import io.adana.infinite.framework.web.resolver.impl.DefaultIdempotentResolver;
import io.adana.infinite.framework.web.resolver.IdempotentResolver;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @author sakura
 * @version v1.0
 * @description implementing idempotence for the interface
 * @datetime 2023-10-18 11:37
 */
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface Idempotent {

    /**
     * arguments in the method.
     *
     * @return {@link java.lang.String}
     */
    String argument() default "";

    /**
     * return the message when failed.
     *
     * @return {@link java.lang.String}
     */
    String message() default "duplicate message, please try again later.";

    /**
     * the time for waiting, the default value is 500, and the unit is millisecond.
     *
     * @return {@link java.lang.Integer}
     */
    long waitTimeout() default 3000;

    /**
     * arguments resolver which implementing the idempotentResolver
     *
     * @return {@link IdempotentResolver}
     */
    Class<? extends IdempotentResolver> argsResolver() default DefaultIdempotentResolver.class;
}
