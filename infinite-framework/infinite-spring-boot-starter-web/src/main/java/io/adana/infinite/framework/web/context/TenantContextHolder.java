package io.adana.infinite.framework.web.context;

import com.alibaba.ttl.TransmittableThreadLocal;

/**
 * 多租户上下文 Holder
 *
 * <p>使用 {@link TransmittableThreadLocal} 实现跨线程池传递，确保在 @Async、线程池等场景下租户上下文不丢失。
 *
 * @author stanley
 */
public class TenantContextHolder {

    /** 当前租户编号 */
    private static final ThreadLocal<Long> TENANT_ID = new TransmittableThreadLocal<>();

    /** 是否忽略租户 */
    private static final ThreadLocal<Boolean> IGNORE = new TransmittableThreadLocal<>();

    /**
     * 获得租户编号
     *
     * @return 租户编号
     */
    public static Long getTenantId() {
        return TENANT_ID.get();
    }

    /**
     * 获得租户编号。如果不存在，则抛出 NullPointerException 异常
     *
     * @return 租户编号
     */
    public static Long getRequiredTenantId() {
        Long tenantId = getTenantId();
        if (tenantId == null) {
            throw new NullPointerException("TenantContextHolder 不存在租户编号！");
        }
        return tenantId;
    }

    /**
     * 设置租户编号
     *
     * @param tenantId 租户编号
     */
    public static void setTenantId(Long tenantId) {
        TENANT_ID.set(tenantId);
    }

    /**
     * 设置是否忽略租户
     *
     * @param ignore 是否忽略
     */
    public static void setIgnore(Boolean ignore) {
        IGNORE.set(ignore);
    }

    /**
     * 当前是否忽略租户
     *
     * @return 是否忽略
     */
    public static boolean isIgnore() {
        return Boolean.TRUE.equals(IGNORE.get());
    }

    /** 清理上下文 */
    public static void clear() {
        TENANT_ID.remove();
        IGNORE.remove();
    }
}
