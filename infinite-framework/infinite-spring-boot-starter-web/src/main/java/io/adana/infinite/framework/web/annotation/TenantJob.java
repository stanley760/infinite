package io.adana.infinite.framework.web.annotation;

import io.adana.infinite.framework.web.aspect.job.TenantJobAspect;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 多租户 Job 注解
 *
 * <p>标记定时任务需要按租户逐个执行。由 {@link TenantJobAspect} 拦截处理。
 *
 * @author stanley
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface TenantJob {}
