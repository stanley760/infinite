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
 * <p>配合不同 Job 框架时的行为：
 *
 * <ul>
 *   <li>XXL-Job：全量租户串行执行，每个租户的结果通过 {@code XxlJobHelper.log} 输出到调度中心， 整体失败时标记调度失败（触发告警/失败重试）
 *   <li>ElasticJob：分片总数大于 1 时，租户按 {@code tenantId % 分片总数} 打散到各分片执行； 整体失败时抛出异常记录失败，开启 failover
 *       的作业可触发失效转移
 * </ul>
 *
 * <p>注意：Job 框架的重试是作业粒度的，重试会全量重跑所有租户（包括已成功的）， 必须保证 JobHandler 的幂等性。
 *
 * @author stanley
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface TenantJob {}
