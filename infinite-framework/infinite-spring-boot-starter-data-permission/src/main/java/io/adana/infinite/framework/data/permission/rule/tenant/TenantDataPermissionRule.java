package io.adana.infinite.framework.data.permission.rule.tenant;

import com.mybatisflex.core.dialect.OperateType;
import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryColumn;
import com.mybatisflex.core.tenant.TenantManager;
import io.adana.infinite.framework.data.permission.rule.DataPermissionRule;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

/**
 * 基于租户的 {@link DataPermissionRule} 数据权限规则实现
 *
 * <p>复用 MyBatis-Flex 内置 {@link TenantManager} + {@link com.mybatisflex.core.tenant.TenantFactory}
 * 机制，在数据权限框架中统一管理租户条件。
 *
 * <p>租户条件与部门条件等通过 AND 组合，确保同时满足租户隔离和部门权限。
 *
 * <p>支持通过 {@link TenantManager#withoutTenantCondition(Runnable)} 忽略租户条件。
 *
 * @author stanley
 */
@Slf4j
public class TenantDataPermissionRule implements DataPermissionRule {

    private static final String TENANT_COLUMN_NAME = "tenant_id";

    /** 需要租户隔离的表名集合 */
    private final Set<String> TABLE_NAMES = new HashSet<>();

    /** 租户字段配置，key：表名，value：字段名 */
    private final Set<String> tenantColumnNames = new HashSet<>();

    @Override
    public Set<String> getTableNames() {
        return TABLE_NAMES;
    }

    @Override
    public QueryCondition buildCondition(String tableName, String tableAlias, OperateType operateType) {
        // 忽略租户条件
        if (TenantManager.isIgnoreTenantCondition()) {
            return null;
        }

        // 获取租户 ID
        Object[] tenantIds = TenantManager.getTenantIds();
        if (tenantIds == null || tenantIds.length == 0) {
            return null;
        }

        // 不在此规则的表名集合中
        if (!TABLE_NAMES.contains(tableName)) {
            return null;
        }

        // 构建 tenant_id IN (xxx) 条件
        String columnName = TENANT_COLUMN_NAME;
        QueryColumn column =
                new QueryColumn(tableAlias != null ? tableAlias : tableName, columnName);

        if (tenantIds.length == 1) {
            return column.eq(tenantIds[0]);
        }
        return column.in(tenantIds);
    }

    @Override
    public String buildSqlCondition(String tableName, OperateType operateType) {
        if (TenantManager.isIgnoreTenantCondition()) {
            return null;
        }

        Object[] tenantIds = TenantManager.getTenantIds();
        if (tenantIds == null || tenantIds.length == 0) {
            return null;
        }

        if (!TABLE_NAMES.contains(tableName)) {
            return null;
        }

        if (tenantIds.length == 1) {
            return TENANT_COLUMN_NAME + " = " + tenantIds[0];
        }
        String inValues =
                Arrays.stream(tenantIds).map(Object::toString).collect(Collectors.joining(","));
        return TENANT_COLUMN_NAME + " IN (" + inValues + ")";
    }

    // ==================== 添加配置 ====================

    /**
     * 添加需要租户隔离的表
     *
     * @param tableName 表名
     */
    public void addTenantTable(String tableName) {
        TABLE_NAMES.add(tableName);
    }

    /**
     * 批量添加需要租户隔离的表
     *
     * @param tableNames 表名数组
     */
    public void addTenantTables(String... tableNames) {
        TABLE_NAMES.addAll(Arrays.asList(tableNames));
    }
}
