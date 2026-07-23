package io.adana.infinite.framework.data.permission.rule.dept;

/**
 * {@link DeptDataPermissionRule} 的自定义配置接口
 *
 * <p>业务模块通过实现此接口，注册表-字段映射关系。
 *
 * <p>使用示例：
 *
 * <pre>{@code
 * @Bean
 * public DeptDataPermissionRuleCustomizer deptCustomizer() {
 *     return rule -> {
 *         rule.addDeptColumn(DeptEntity.class);           // dept_id 字段
 *         rule.addUserColumn(UserEntity.class);           // creator_id 字段
 *         rule.addDeptColumn(CustomEntity.class, "org_id"); // 自定义字段名
 *     };
 * }
 * }</pre>
 *
 * @author stanley
 */
@FunctionalInterface
public interface DeptDataPermissionRuleCustomizer {

    /**
     * 自定义该权限规则
     *
     * <p>1. 调用 {@link DeptDataPermissionRule#addDeptColumn(Class, String)} 方法，配置基于 dept_id 的过滤规则
     *
     * <p>2. 调用 {@link DeptDataPermissionRule#addUserColumn(Class, String)} 方法，配置基于 creator_id 的过滤规则
     *
     * @param rule 权限规则
     */
    void customize(DeptDataPermissionRule rule);
}
