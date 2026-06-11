package io.adana.infinite.framework.datapermission.rule;

import io.adana.infinite.framework.datapermission.cache.DataPermissionExpressionCache;
import io.adana.infinite.framework.datapermission.core.DataPermissionContext;
import io.adana.infinite.framework.datapermission.core.DataPermissionExpression;
import io.adana.infinite.framework.datapermission.core.DataPermissionRule;
import io.adana.infinite.framework.datapermission.logging.DataPermissionLogger;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * 数据权限规则抽象基类
 * <p>
 * 提供通用的规则求值框架：缓存检查、上下文构建、日志记录。
 * 子类只需实现 {@link #doEvaluate} 方法即可。
 * </p>
 *
 * @author stanley
 */
@Slf4j
public abstract class AbstractDataPermissionRule implements DataPermissionRule {

    protected final DataPermissionExpressionCache expressionCache;
    protected final DataPermissionLogger permissionLogger;

    /** 该规则适用的表名集合（由子类或配置填充） */
    protected Set<String> applicableTables = Collections.emptySet();

    protected AbstractDataPermissionRule(DataPermissionExpressionCache expressionCache,
                                         DataPermissionLogger permissionLogger) {
        this.expressionCache = expressionCache;
        this.permissionLogger = permissionLogger;
    }

    /**
     * 设置适用的表名集合
     */
    public void setApplicableTables(Set<String> applicableTables) {
        this.applicableTables = applicableTables;
    }

    @Override
    public boolean matchesTable(String tableName) {
        return applicableTables.contains(tableName);
    }

    @Override
    public DataPermissionExpression evaluate(DataPermissionContext context) {
        if (context == null || context.getUserId() == null) {
            permissionLogger.logRuleSkipped(getType(), context, "no user context");
            return DataPermissionExpression.denyAll(
                    context != null ? context.getTableName() : "unknown", getType());
        }

        // 子类实现具体求值逻辑
        DataPermissionExpression expression = doEvaluate(context);

        // 记录规则生效日志
        if (expression != null) {
            permissionLogger.logRuleApplied(getType(), context, expression);
        }

        return expression;
    }

    /**
     * 子类实现具体求值逻辑
     *
     * @param context 求值上下文
     * @return 权限表达式
     */
    protected abstract DataPermissionExpression doEvaluate(DataPermissionContext context);

    /**
     * 构建列名（优先使用上下文中的 columnName，否则使用默认列名）
     *
     * @param context       上下文
     * @param defaultColumn 默认列名
     * @return 实际使用的列名
     */
    protected String resolveColumnName(DataPermissionContext context, String defaultColumn) {
        return context.getColumnName() != null ? context.getColumnName() : defaultColumn;
    }
}
