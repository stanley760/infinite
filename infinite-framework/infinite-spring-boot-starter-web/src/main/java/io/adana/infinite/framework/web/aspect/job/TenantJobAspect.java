package io.adana.infinite.framework.web.aspect.job;

import io.adana.infinite.framework.common.context.TenantContextHolder;
import io.adana.infinite.framework.common.job.TenantJobFrameworkAdapter;
import io.adana.infinite.framework.web.annotation.TenantJob;
import io.adana.infinite.framework.web.service.tenant.TenantFrameworkService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.ObjectProvider;

/**
 * 多租户 Job AOP 切面
 *
 * <p>任务执行时，获取所有租户，逐个执行 Job 的逻辑。
 *
 * <p>执行过程中会回调匹配到的 {@link TenantJobFrameworkAdapter}（由 xxl-job / elasticjob 等具体 Job 框架的 starter
 * 提供），实现分片过滤、执行日志上报与整体失败上报。
 *
 * <p>注意：
 *
 * <ul>
 *   <li>需要保证 JobHandler 的幂等性，因为重试时已执行成功的租户也会再次执行
 *   <li>租户是同一线程串行执行，保证 TenantContextHolder、XxlJobContext 等 ThreadLocal 上下文可用；
 *       如果改为并行执行，需要自行向子线程传播这些上下文
 * </ul>
 *
 * @author stanley
 */
@Aspect
@RequiredArgsConstructor
@Slf4j
public class TenantJobAspect {

    private final TenantFrameworkService tenantFrameworkService;

    private final ObjectProvider<TenantJobFrameworkAdapter> frameworkAdapters;

    @Around("@annotation(tenantJob)")
    public Object around(ProceedingJoinPoint joinPoint, TenantJob tenantJob) throws Throwable {
        List<Long> tenantIds = tenantFrameworkService.getTenantIds();
        if (tenantIds == null || tenantIds.isEmpty()) {
            return null;
        }

        // 匹配当前 Job 框架（xxl-job / elasticjob）的适配器，可能不存在
        TenantJobFrameworkAdapter adapter =
                frameworkAdapters
                        .orderedStream()
                        .filter(item -> item.matches(joinPoint))
                        .findFirst()
                        .orElse(null);

        // 适配器可对租户做过滤，例如 ElasticJob 按分片打散
        if (adapter != null) {
            tenantIds = adapter.filterTenantIds(joinPoint, tenantIds);
        }

        Map<Long, String> results = new LinkedHashMap<>();
        boolean success = true;
        // 串行逐租户执行
        for (Long tenantId : tenantIds) {
            Object result = null;
            Throwable error = null;
            try {
                result = execute(tenantId, joinPoint);
            } catch (Throwable e) {
                error = e;
            }
            results.put(
                    tenantId,
                    error != null ? error.getMessage() : result == null ? "" : result.toString());
            if (error != null) {
                success = false;
                log.error(
                        "[TenantJobAspect][租户({}) 执行任务({}) 发生异常]",
                        tenantId,
                        joinPoint.getSignature(),
                        error);
            }
            if (adapter != null) {
                adapter.onTenantFinish(tenantId, result, error);
            }
        }

        if (adapter != null) {
            // 整体失败时由适配器向 Job 框架上报（handleFail / 抛异常触发 failover），不再静默吞掉
            adapter.onAllFinish(results, success);
        }
        if (success) {
            log.info("[TenantJobAspect][任务({}) 执行成功，结果: {}]", joinPoint.getSignature(), results);
        } else {
            log.error("[TenantJobAspect][任务({}) 执行失败，结果: {}]", joinPoint.getSignature(), results);
        }
        return null;
    }

    /**
     * 使用指定租户执行 Job 逻辑，执行完成后恢复原租户上下文
     *
     * <p>说明：不使用 {@code TenantUtils#execute}，因为其 Callable 重载会把异常包装成 RuntimeException，而
     * joinPoint.proceed() 抛出的 Throwable 也无法直接作为方法引用传入。
     *
     * @param tenantId 租户编号
     * @param joinPoint 切点
     * @return Job 执行结果
     * @throws Throwable Job 执行异常
     */
    private Object execute(Long tenantId, ProceedingJoinPoint joinPoint) throws Throwable {
        Long oldTenantId = TenantContextHolder.getTenantId();
        Boolean oldIgnore = TenantContextHolder.isIgnore();
        try {
            TenantContextHolder.setTenantId(tenantId);
            TenantContextHolder.setIgnore(false);
            return joinPoint.proceed();
        } finally {
            TenantContextHolder.setTenantId(oldTenantId);
            TenantContextHolder.setIgnore(oldIgnore);
        }
    }
}
