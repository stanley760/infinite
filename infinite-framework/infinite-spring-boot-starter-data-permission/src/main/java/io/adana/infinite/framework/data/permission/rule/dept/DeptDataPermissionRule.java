package io.adana.infinite.framework.data.permission.rule.dept;

import com.mybatisflex.core.dialect.OperateType;
import com.mybatisflex.core.query.Brackets;
import com.mybatisflex.core.query.QueryColumn;
import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.table.TableInfo;
import com.mybatisflex.core.table.TableInfoFactory;
import io.adana.infinite.framework.common.system.permission.PermissionCommonApi;
import io.adana.infinite.framework.common.system.permission.dto.DeptDataPermissionRespDTO;
import io.adana.infinite.framework.data.permission.rule.DataPermissionRule;
import io.adana.infinite.security.LoginUser;
import io.adana.infinite.security.util.SecurityFrameworkUtil;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 基于部门的 {@link DataPermissionRule} 数据权限规则实现
 *
 * <p>注意，使用 DeptDataPermissionRule 时，需要保证表中有 dept_id 部门编号的字段，可自定义。
 *
 * <p>实际业务场景下，会存在一个经典的问题：当用户修改部门时，冗余的 dept_id 是否需要修改？
 * <ol>
 *   <li>一般情况下，dept_id 不进行修改，则会导致用户看不到之前的数据。</li>
 *   <li>部分情况下，希望该用户还是能看到之前的数据，则有两种方式解决：
 *     <ol type="a">
 *       <li>编写洗数据的脚本，将 dept_id 修改成新部门的编号；最终过滤条件是 WHERE dept_id = ?</li>
 *       <li>洗数据涉及数据量较大，可采用 user_id 进行过滤；最终过滤条件是 WHERE user_id IN (?, ?, ? ...)</li>
 *       <li>想要保证原 dept_id 和 user_id 都可以看的到，使用 OR 条件；最终过滤条件是 WHERE dept_id = ? OR user_id IN (?, ?, ? ...)</li>
 *     </ol>
 *   </li>
 * </ol>
 *
 * @author stanley
 */
@AllArgsConstructor
@Slf4j
public class DeptDataPermissionRule implements DataPermissionRule {

    /** LoginUser 的 Context 缓存 Key */
    protected static final String CONTEXT_KEY = DeptDataPermissionRule.class.getSimpleName();

    private static final String DEPT_COLUMN_NAME = "dept_id";
    private static final String USER_COLUMN_NAME = "creator_id";

    private final PermissionCommonApi permissionApi;

    /**
     * 基于部门的表字段配置
     *
     * <p>一般情况下，每个表的部门编号字段是 dept_id，通过该配置自定义。
     *
     * <p>key：表名 value：字段名
     */
    private final Map<String, String> deptColumns = new HashMap<>();

    /**
     * 基于用户的表字段配置
     *
     * <p>一般情况下，每个表的用户编号字段是 creator_id，通过该配置自定义。
     *
     * <p>key：表名 value：字段名
     */
    private final Map<String, String> userColumns = new HashMap<>();

    /** 所有表名，是 {@link #deptColumns} 和 {@link #userColumns} 的合集 */
    private final Set<String> TABLE_NAMES = new HashSet<>();

    @Override
    public Set<String> getTableNames() {
        return TABLE_NAMES;
    }

    @Override
    public QueryCondition buildCondition(String tableName, String tableAlias, OperateType operateType) {
        // 只有有登录用户的情况下，才进行数据权限的处理
        LoginUser loginUser = SecurityFrameworkUtil.getLoginUser();
        if (loginUser == null) {
            return null;
        }

        // 跨租户访问时跳过
        if (SecurityFrameworkUtil.skipPermissionCheck()) {
            return null;
        }

        // 获得数据权限
        DeptDataPermissionRespDTO deptDataPermission =
                loginUser.getContext(CONTEXT_KEY, DeptDataPermissionRespDTO.class);
        // 从上下文中拿不到，则调用逻辑进行获取
        if (deptDataPermission == null) {
            deptDataPermission =
                    permissionApi.getDeptDataPermission(loginUser.getId()).getCheckedData();
            if (deptDataPermission == null) {
                log.error(
                        "[buildCondition][LoginUser({}) 获取数据权限为 null]",
                        loginUser.getId());
                throw new NullPointerException(
                        String.format(
                                "LoginUser(%d) Table(%s) 未返回数据权限", loginUser.getId(), tableName));
            }
            // 添加到上下文中，避免重复计算
            loginUser.setContext(CONTEXT_KEY, deptDataPermission);
        }

        // 情况一，如果是 ALL 可查看全部，则无需拼接条件
        if (Boolean.TRUE.equals(deptDataPermission.getAll())) {
            return null;
        }

        // 情况二，即不能查看部门，又不能查看自己，则说明 100% 无权限
        if (CollectionUtils.isEmpty(deptDataPermission.getDeptIds())
                && !Boolean.TRUE.equals(deptDataPermission.getSelf())) {
            // 返回一个永假条件 WHERE 1 = 0
            return new QueryColumn("1").eq(0);
        }

        // 情况三，拼接 Dept 和 User 的条件，最后组合
        QueryCondition deptCondition =
                buildDeptQueryCondition(tableName, tableAlias, deptDataPermission.getDeptIds());
        QueryCondition userCondition =
                buildUserQueryCondition(
                        tableName, tableAlias, deptDataPermission.getSelf(), loginUser.getId());

        if (deptCondition == null && userCondition == null) {
            log.warn(
                    "[buildCondition][LoginUser({}) Table({}/{}) DeptDataPermission({}) 构建的条件为空]",
                    loginUser.getId(),
                    tableName,
                    tableAlias,
                    deptDataPermission);
            // 返回一个永假条件
            return new QueryColumn("1").eq(0);
        }
        if (deptCondition == null) {
            return userCondition;
        }
        if (userCondition == null) {
            return deptCondition;
        }
        // 目前，如果有指定部门 + 可查看自己，采用 OR 条件。即，WHERE (dept_id IN ? OR creator_id = ?)
        return new Brackets(deptCondition.or(userCondition));
    }

    @Override
    public String buildSqlCondition(String tableName, OperateType operateType) {
        // 只有有登录用户的情况下，才进行数据权限的处理
        LoginUser loginUser = SecurityFrameworkUtil.getLoginUser();
        if (loginUser == null) {
            return null;
        }

        if (SecurityFrameworkUtil.skipPermissionCheck()) {
            return null;
        }

        DeptDataPermissionRespDTO deptDataPermission =
                loginUser.getContext(CONTEXT_KEY, DeptDataPermissionRespDTO.class);
        if (deptDataPermission == null) {
            deptDataPermission =
                    permissionApi.getDeptDataPermission(loginUser.getId()).getCheckedData();
            if (deptDataPermission == null) {
                // 无权限
                return "1 = 0";
            }
            loginUser.setContext(CONTEXT_KEY, deptDataPermission);
        }

        if (Boolean.TRUE.equals(deptDataPermission.getAll())) {
            return null;
        }

        if (CollectionUtils.isEmpty(deptDataPermission.getDeptIds())
                && !Boolean.TRUE.equals(deptDataPermission.getSelf())) {
            return "1 = 0";
        }

        String deptSql = buildDeptSqlCondition(tableName, deptDataPermission.getDeptIds());
        String userSql =
                buildUserSqlCondition(
                        tableName, deptDataPermission.getSelf(), loginUser.getId());

        if (deptSql == null && userSql == null) {
            return "1 = 0";
        }
        if (deptSql == null) {
            return userSql;
        }
        if (userSql == null) {
            return deptSql;
        }
        // OR 组合
        return "(" + deptSql + " OR " + userSql + ")";
    }

    // ========== QueryCondition 构建 ==========

    private QueryCondition buildDeptQueryCondition(
            String tableName, String tableAlias, Set<Long> deptIds) {
        String columnName = deptColumns.get(tableName);
        if (StringUtils.isEmpty(columnName)) {
            return null;
        }
        if (CollectionUtils.isEmpty(deptIds)) {
            return null;
        }
        QueryColumn column =
                new QueryColumn(tableAlias != null ? tableAlias : tableName, columnName);
        return column.in(deptIds);
    }

    private QueryCondition buildUserQueryCondition(
            String tableName, String tableAlias, Boolean self, Long userId) {
        if (!Boolean.TRUE.equals(self)) {
            return null;
        }
        String columnName = userColumns.get(tableName);
        if (StringUtils.isEmpty(columnName)) {
            return null;
        }
        QueryColumn column =
                new QueryColumn(tableAlias != null ? tableAlias : tableName, columnName);
        return column.eq(userId);
    }

    // ========== SQL 片段构建 ==========

    private String buildDeptSqlCondition(String tableName, Set<Long> deptIds) {
        String columnName = deptColumns.get(tableName);
        if (StringUtils.isEmpty(columnName)) {
            return null;
        }
        if (CollectionUtils.isEmpty(deptIds)) {
            return null;
        }
        String inValues = deptIds.stream().map(String::valueOf).collect(Collectors.joining(","));
        return columnName + " IN (" + inValues + ")";
    }

    private String buildUserSqlCondition(String tableName, Boolean self, Long userId) {
        if (!Boolean.TRUE.equals(self)) {
            return null;
        }
        String columnName = userColumns.get(tableName);
        if (StringUtils.isEmpty(columnName)) {
            return null;
        }
        return columnName + " = " + userId;
    }

    // ==================== 添加配置 ====================

    /**
     * 添加部门字段配置（使用默认字段名 dept_id）
     *
     * @param entityClass 实体类
     */
    public void addDeptColumn(Class<?> entityClass) {
        addDeptColumn(entityClass, DEPT_COLUMN_NAME);
    }

    /**
     * 添加部门字段配置
     *
     * @param entityClass 实体类
     * @param columnName 字段名
     */
    public void addDeptColumn(Class<?> entityClass, String columnName) {
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(entityClass);
        if (tableInfo == null) {
            log.warn("[addDeptColumn][EntityClass({}) 未找到 TableInfo]", entityClass.getSimpleName());
            return;
        }
        addDeptColumn(tableInfo.getTableName(), columnName);
    }

    /**
     * 添加部门字段配置
     *
     * @param tableName 表名
     * @param columnName 字段名
     */
    public void addDeptColumn(String tableName, String columnName) {
        deptColumns.put(tableName, columnName);
        TABLE_NAMES.add(tableName);
    }

    /**
     * 添加用户字段配置（使用默认字段名 creator_id）
     *
     * @param entityClass 实体类
     */
    public void addUserColumn(Class<?> entityClass) {
        addUserColumn(entityClass, USER_COLUMN_NAME);
    }

    /**
     * 添加用户字段配置
     *
     * @param entityClass 实体类
     * @param columnName 字段名
     */
    public void addUserColumn(Class<?> entityClass, String columnName) {
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(entityClass);
        if (tableInfo == null) {
            log.warn("[addUserColumn][EntityClass({}) 未找到 TableInfo]", entityClass.getSimpleName());
            return;
        }
        addUserColumn(tableInfo.getTableName(), columnName);
    }

    /**
     * 添加用户字段配置
     *
     * @param tableName 表名
     * @param columnName 字段名
     */
    public void addUserColumn(String tableName, String columnName) {
        userColumns.put(tableName, columnName);
        TABLE_NAMES.add(tableName);
    }
}
