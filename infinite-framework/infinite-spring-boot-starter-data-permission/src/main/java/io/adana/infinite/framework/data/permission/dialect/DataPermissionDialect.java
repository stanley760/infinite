package io.adana.infinite.framework.data.permission.dialect;

import com.mybatisflex.core.dialect.OperateType;
import com.mybatisflex.core.dialect.impl.CommonsDialectImpl;
import com.mybatisflex.core.query.CPI;
import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryTable;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.table.TableInfo;
import io.adana.infinite.framework.data.permission.context.DataPermissionContextHolder;
import io.adana.infinite.framework.data.permission.rule.DataPermissionRule;
import io.adana.infinite.framework.data.permission.rule.DataPermissionRuleFactory;
import io.adana.infinite.security.util.SecurityFrameworkUtil;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 数据权限方言
 *
 * <p>基于 MyBatis-Flex 的 {@code IDialect.prepareAuth()} 机制，在 SQL 生成阶段直接追加数据权限条件，
 * 完全绕过 JSqlParser 解析开销。
 *
 * <p>核心原理：重写 {@code prepareAuth} 三个重载方法，覆盖所有操作场景：
 * <ol>
 *   <li>{@link #prepareAuth(QueryWrapper, OperateType)} — QueryWrapper 模式</li>
 *   <li>{@link #prepareAuth(TableInfo, StringBuilder, OperateType)} — Entity 模式</li>
 *   <li>{@link #prepareAuth(String, String, StringBuilder, OperateType)} — Row 模式</li>
 * </ol>
 *
 * <p>与 yudao 方案对比：
 * <ul>
 *   <li>yudao: SQL 执行 → JSqlParser 解析 AST → 修改 → 重建 SQL → 执行（两次 SQL 处理）</li>
 *   <li>本方案: SQL 生成阶段直接追加条件 → 执行（零额外解析）</li>
 * </ul>
 *
 * @author stanley
 */
@RequiredArgsConstructor
@Slf4j
public class DataPermissionDialect extends CommonsDialectImpl {

    private final DataPermissionRuleFactory ruleFactory;

    // ==================== QueryWrapper 模式（最常用） ====================

    @Override
    public void prepareAuth(QueryWrapper queryWrapper, OperateType operateType) {
        // 特殊：跨租户访问
        if (SecurityFrameworkUtil.skipPermissionCheck()) {
            return;
        }

        // 数据权限被禁用
        if (DataPermissionContextHolder.isDisabled()) {
            return;
        }

        // 获取生效的规则
        List<DataPermissionRule> rules = ruleFactory.getEffectiveDataPermissionRules();
        if (rules == null || rules.isEmpty()) {
            return;
        }

        // 获取 QueryWrapper 涉及的表
        List<QueryTable> tables = CPI.getQueryTables(queryWrapper);
        if (tables == null || tables.isEmpty()) {
            return;
        }

        // 为每个表的每个规则追加条件
        for (QueryTable table : tables) {
            for (DataPermissionRule rule : rules) {
                if (!rule.getTableNames().contains(table.getName())) {
                    continue;
                }

                QueryCondition condition =
                        rule.buildCondition(table.getName(), table.getAlias(), operateType);
                if (condition != null) {
                    queryWrapper.and(condition);
                }
            }
        }
    }

    // ==================== Entity 模式（BaseMapper 操作） ====================

    @Override
    public void prepareAuth(TableInfo tableInfo, StringBuilder sql, OperateType operateType) {
        if (SecurityFrameworkUtil.skipPermissionCheck()) {
            return;
        }

        if (DataPermissionContextHolder.isDisabled()) {
            return;
        }

        List<DataPermissionRule> rules = ruleFactory.getEffectiveDataPermissionRules();
        if (rules == null || rules.isEmpty()) {
            return;
        }

        for (DataPermissionRule rule : rules) {
            if (!rule.getTableNames().contains(tableInfo.getTableName())) {
                continue;
            }

            String condition = rule.buildSqlCondition(tableInfo.getTableName(), operateType);
            if (condition != null) {
                sql.append(" AND ").append(condition);
            }
        }
    }

    // ==================== Row 模式 ====================

    @Override
    public void prepareAuth(
            String schema, String tableName, StringBuilder sql, OperateType operateType) {
        if (SecurityFrameworkUtil.skipPermissionCheck()) {
            return;
        }

        if (DataPermissionContextHolder.isDisabled()) {
            return;
        }

        List<DataPermissionRule> rules = ruleFactory.getEffectiveDataPermissionRules();
        if (rules == null || rules.isEmpty()) {
            return;
        }

        for (DataPermissionRule rule : rules) {
            if (!rule.getTableNames().contains(tableName)) {
                continue;
            }

            String condition = rule.buildSqlCondition(tableName, operateType);
            if (condition != null) {
                sql.append(" AND ").append(condition);
            }
        }
    }
}
