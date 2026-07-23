package io.adana.infinite.framework.data.permission.rule;

import java.util.List;

/**
 * {@link DataPermissionRule} 工厂接口
 *
 * <p>作为 {@link DataPermissionRule} 的容器，提供管理能力。
 *
 * @author stanley
 */
public interface DataPermissionRuleFactory {

    /**
     * 获得所有数据权限规则数组
     *
     * @return 数据权限规则数组
     */
    List<DataPermissionRule> getDataPermissionRules();

    /**
     * 获得当前上下文生效的数据权限规则数组
     *
     * <p>根据 {@link io.adana.infinite.framework.data.permission.context.DataPermissionContextHolder}
     * 中的注解配置，过滤出实际生效的规则。
     *
     * @return 生效的数据权限规则数组
     */
    List<DataPermissionRule> getEffectiveDataPermissionRules();
}
