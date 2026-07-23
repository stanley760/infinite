package io.adana.infinite.framework.data.permission.rule;

import com.mybatisflex.core.dialect.OperateType;
import com.mybatisflex.core.query.QueryCondition;
import java.util.Set;

/**
 * 数据权限规则接口
 *
 * <p>通过实现此接口，自定义数据权限规则。例如部门级权限、租户隔离、地区规则等。
 *
 * <p>本接口使用 MyBatis-Flex 原生 {@link QueryCondition} ，
 * 在 SQL 生成阶段直接追加条件，零解析开销。
 *
 * @author stanley
 */
public interface DataPermissionRule {

    /**
     * 返回需要生效的表名集合
     *
     * <p>数据权限基于 SQL 重写，通过 WHERE 条件返回只有权限的数据。 只有在此集合中的表才会应用此规则。
     *
     * @return 表名集合
     */
    Set<String> getTableNames();

    /**
     * 根据表名和别名，构建 QueryWrapper 模式下的 WHERE 过滤条件
     *
     * <p>用于 {@code prepareAuth(QueryWrapper, OperateType)} 场景。
     *
     * @param tableName 表名
     * @param tableAlias 表别名，可能为 null
     * @param operateType 操作类型
     * @return 过滤条件，返回 null 表示无需添加条件
     */
    QueryCondition buildCondition(String tableName, String tableAlias, OperateType operateType);

    /**
     * 根据表名，构建 Entity/Row 模式下的 WHERE 过滤 SQL 片段
     *
     * <p>用于 {@code prepareAuth(TableInfo, StringBuilder, OperateType)} 和 {@code
     * prepareAuth(String, String, StringBuilder, OperateType)} 场景。 直接返回 SQL 条件字符串，如
     * {@code "dept_id IN (1,2,3)"}。
     *
     * @param tableName 表名
     * @param operateType 操作类型
     * @return SQL 条件片段，返回 null 表示无需添加条件
     */
    String buildSqlCondition(String tableName, OperateType operateType);
}
