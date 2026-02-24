/**
 * Created on 2018/2/1.
 */
package io.adana.infinite.framework.cache.common.config.annotation;

import io.adana.infinite.framework.cache.common.core.constant.CacheConstant;

import java.lang.annotation.*;
import java.util.concurrent.TimeUnit;

/**
 * @author huangli
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.FIELD})
public @interface CacheRefresh {

    int refresh();

    int expireRefreshAfterLastAccess() default CacheConstant.UNDEFINED_INT;

    int refreshLockTimeout() default CacheConstant.UNDEFINED_INT;

    TimeUnit timeUnit() default TimeUnit.SECONDS;

}
