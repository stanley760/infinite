/**
 * Created on 2018/1/22.
 */
package io.adana.infinite.framework.cache.common.config.annotation;

import io.adana.infinite.framework.cache.common.core.constant.CacheConstant;

import java.lang.annotation.*;

/**
 * @author huangli
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Repeatable(CacheInvalidateContainer.class)
@Target(ElementType.METHOD)
public @interface CacheInvalidate {

    /**
     * If you want to use multi backend cache system, you can setup multi "cache area" in configuration,
     * this attribute specifies the name of the "cache area" you want to use.
     * @return the name of cache area
     */
    String group() default CacheConstant.DEFAULT_GROUP;

    /**
     * The name of this Cache instance which need a remove operation.
     * @return the name of the cache which need a remove operation
     */
    String name();

    /**
     * Specify the key by expression script, optional. If not specified,
     * use all parameters of the target method and keyConvertor to generate one.
     * @return an expression script which specifies key
     */
    String key() default CacheConstant.UNDEFINED_STRING;

    /**
     * Expression script used for conditioning the cache operation, the operation is vetoed when evaluation result is false.
     * Evaluation occurs after real method invocation so we can refer <code>#result</code> in script.
     */
    String condition() default CacheConstant.UNDEFINED_STRING;

    /**
     * If evaluated key is an array or an instance of java.lang.Iterable,
     * set multi to true indicates jetcache to invalidate each element of the iterable keys.
     */
    boolean multi() default CacheConstant.DEFAULT_MULTI;
}
