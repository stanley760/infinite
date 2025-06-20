/**
 * Created on 2018/1/23.
 */
package io.adana.infinite.framework.cache.common.config.annotation;

import io.adana.infinite.framework.cache.common.core.constant.CacheConstant;

import java.lang.annotation.*;

/**
 * @author huangli
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface CacheUpdate {
    /**
     * If you want to use multi backend cache system, you can setup multi "cache group" in configuration,
     * this attribute specifies the name of the "cache group" you want to use.
     * @return the name of cache group
     */
    String group() default CacheConstant.DEFAULT_GROUP;

    /**
     * The name of this Cache instance which need a update operation.
     * @return the name of the cache which need a update operation
     */
    String name();

    /**
     * Specify the key by expression script, optional. If not specified,
     * use all parameters of the target method and keyConvertor to generate one.
     * @return an expression script which specifies key
     */
    String key() default CacheConstant.UNDEFINED_STRING;

    /**
     * Specify the cache value by expression script.
     * @return an expression script which specifies cache value
     */
    String value();

    /**
     * Expression script used for conditioning the cache operation, the operation is vetoed when evaluation result is false.
     * Evaluation occurs after real method invocation so we can refer <code>#result</code> in script.
     */
    String condition() default CacheConstant.UNDEFINED_STRING;

    /**
     * If both evaluated key and value are array or instance of java.lang.Iterable,
     * set multi to true indicates jetcache to update K/V pair to cache instead of update single converted K/V.
     */
    boolean multi() default CacheConstant.DEFAULT_MULTI;
}
