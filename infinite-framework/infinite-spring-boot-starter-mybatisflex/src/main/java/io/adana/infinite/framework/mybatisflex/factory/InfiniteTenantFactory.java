package io.adana.infinite.framework.mybatisflex.factory;

import com.mybatisflex.core.tenant.TenantFactory;
import io.adana.infinite.framework.common.context.TenantContextHolder;
import java.util.Locale;
import java.util.Set;

/**
 * 多租户DB 工厂（基于MyBatis-Flex实现
 *
 * <p>实现 {@link TenantFactory}，从 {@link TenantContextHolder} 获取当前租户编号并配合 {@link
 * io.adana.infinite.framework.mybatisflex.domain.TenantBaseEntity} {@code tenantIdColumn} 实现 SQL
 * 自动追加 {@code WHERE tenant_id = ?}
 *
 * @author stanley
 */
public class InfiniteTenantFactory implements TenantFactory {

    private final Set<String> ignoreTables;

    public InfiniteTenantFactory(Set<String> ignoreTables) {
        this.ignoreTables = ignoreTables;
    }

    @Override
    @SuppressWarnings("deprecation")
    public Object[] getTenantIds() {
        // 1. 全局忽略
        if (TenantContextHolder.isIgnore()) {
            return null;
        }
        // 2. 无租户编号
        Long tenantId = TenantContextHolder.getTenantId();
        if (tenantId == null) {
            return null;
        }
        return new Object[] {tenantId};
    }

    @Override
    public Object[] getTenantIds(String tableName) {
        // 1. 全局忽略
        if (TenantContextHolder.isIgnore()) {
            return null;
        }
        // 2. 表级忽略（大小写不敏感）
        if (tableName != null && ignoreTables != null) {
            String lower = tableName.toLowerCase(Locale.ROOT);
            if (ignoreTables.stream()
                    .anyMatch(t -> t.equalsIgnoreCase(tableName) || t.equalsIgnoreCase(lower))) {
                return null;
            }
        }
        // 3. 返回当前租户 ID
        Long tenantId = TenantContextHolder.getTenantId();
        if (tenantId == null) {
            return null;
        }
        return new Object[] {tenantId};
    }
}
