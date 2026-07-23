package io.adana.infinite.framework.web.aspect.job;

import io.adana.infinite.framework.web.annotation.TenantJob;
import io.adana.infinite.framework.web.service.tenant.TenantFrameworkService;
import io.adana.infinite.framework.web.utils.TenantUtils;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;

/**
 * 多租户 Job AOP 切面
 *
 * <p>任务执行时，获取所有租户，逐个执行 Job 的逻辑。
 *
 * <p>注意：需要保证 JobHandler 的幂等性，因为重试时已执行成功的租户也会再次执行。
 *
 * @author stanley
 */
@Aspect
@RequiredArgsConstructor
@Slf4j
public class TenantJobAspect {

    private final TenantFrameworkService tenantFrameworkService;

    @Around("@annotation(tenantJob)")
    public void around(ProceedingJoinPoint joinPoint, TenantJob tenantJob) {
        List<Long> tenantIds = tenantFrameworkService.getTenantIds();
        if (tenantIds == null || tenantIds.isEmpty()) {
            return;
        }

        Map<Long, String> results = new ConcurrentHashMap<>();
        AtomicBoolean success = new AtomicBoolean(true);
        tenantIds.forEach(
                tenantId ->
                        TenantUtils.execute(
                                tenantId,
                                () -> {
                                    try {
                                        // TODO: 这里需要对elasticJob和xxlJob 进行处理
                                        Object result = joinPoint.proceed();
                                        results.put(
                                                tenantId, result == null ? "" : result.toString());
                                    } catch (Throwable e) {
                                        results.put(tenantId, e.getMessage());
                                        success.set(false);
                                        log.error(
                                                "[TenantJobAspect][租户({}) 执行任务({}) 发生异常]",
                                                tenantId,
                                                joinPoint.getSignature(),
                                                e);
                                    }
                                }));

        if (success.get()) {
            log.info("[TenantJobAspect][任务({}) 执行成功，结果: {}]", joinPoint.getSignature(), results);
        } else {
            log.error("[TenantJobAspect][任务({}) 执行失败，结果: {}]", joinPoint.getSignature(), results);
        }
    }
}
