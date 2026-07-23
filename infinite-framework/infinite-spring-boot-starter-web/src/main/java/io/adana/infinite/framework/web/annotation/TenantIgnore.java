package io.adana.infinite.framework.web.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 忽略租户，标记指定方法不进行租户的自动过滤
 *
 * <p>可添加到方法或类上：
 *
 * <ul>
 *   <li>方法级：仅该方法忽略租户
 *   <li>类级（Controller）：该 Controller 下所有接口自动添加到忽略租户的 URL 集合
 * </ul>
 *
 * @author stanley
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Inherited
@Documented
public @interface TenantIgnore {

    /**
     * 是否开启忽略租户，默认为 true 开启
     *
     * <p>支持 Spring EL 表达式，如果返回 true 则进行租户的忽略
     */
    String enable() default "true";
}
