package io.adana.infinite.framework.web.aspect;

import io.adana.infinite.framework.web.annotation.TenantIgnore;
import io.adana.infinite.framework.common.context.TenantContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;

/**
 * 忽略多租户的 AOP 切面，基�?{@link TenantIgnore} 注解实现
 *
 * <p>适用于一些全局的逻辑，例如定时任务读取所有数据进行处理、缓存全量数据等�?
 *
 * @author stanley
 */
@Aspect
@Slf4j
public class TenantIgnoreAspect {

    @Around("@annotation(tenantIgnore)")
    public Object around(ProceedingJoinPoint joinPoint, TenantIgnore tenantIgnore)
            throws Throwable {
        Boolean oldIgnore = TenantContextHolder.isIgnore();
        try {
            // 解析条件：默�?true 表示忽略
            String enableExpr = tenantIgnore.enable();
            if ("true".equals(enableExpr)) {
                TenantContextHolder.setIgnore(true);
            } else {
                // 支持 SpEL，简化处理：�?"true" 的表达式暂按 true 处理
                TenantContextHolder.setIgnore(true);
            }
            return joinPoint.proceed();
        } finally {
            TenantContextHolder.setIgnore(oldIgnore);
        }
    }
}
