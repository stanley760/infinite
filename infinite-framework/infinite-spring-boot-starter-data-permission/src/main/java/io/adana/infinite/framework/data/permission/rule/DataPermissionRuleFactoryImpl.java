package io.adana.infinite.framework.data.permission.rule;

import io.adana.infinite.framework.data.permission.annotation.DataPermission;
import io.adana.infinite.framework.data.permission.context.DataPermissionContextHolder;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ArrayUtils;

/**
 * 默认的 {@link DataPermissionRuleFactory} 实现类
 *
 * <p>支持通过 {@link DataPermissionContextHolder} 过滤数据权限规则。
 *
 * @author stanley
 */
@RequiredArgsConstructor
public class DataPermissionRuleFactoryImpl implements DataPermissionRuleFactory {

    /** 数据权限规则数组 */
    private final List<DataPermissionRule> rules;

    @Override
    public List<DataPermissionRule> getDataPermissionRules() {
        return rules;
    }

    @Override
    public List<DataPermissionRule> getEffectiveDataPermissionRules() {
        // 1.1 无数据权限规则
        if (CollectionUtils.isEmpty(rules)) {
            return Collections.emptyList();
        }

        // 1.2 数据权限被禁用
        if (DataPermissionContextHolder.isDisabled()) {
            return Collections.emptyList();
        }

        // 1.3 未配置注解，则默认全部规则生效
        DataPermission dataPermission = DataPermissionContextHolder.get();
        if (dataPermission == null) {
            return rules;
        }

        // 1.4 已配置，但禁用
        if (!dataPermission.enable()) {
            return Collections.emptyList();
        }

        // 2.1 已配置，只选择部分规则
        if (ArrayUtils.isNotEmpty(dataPermission.includeRules())) {
            return rules.stream()
                    .filter(
                            rule ->
                                    ArrayUtils.contains(
                                            dataPermission.includeRules(), rule.getClass()))
                    .collect(Collectors.toList());
        }

        // 2.2 已配置，只排除部分规则
        if (ArrayUtils.isNotEmpty(dataPermission.excludeRules())) {
            return rules.stream()
                    .filter(
                            rule ->
                                    !ArrayUtils.contains(
                                            dataPermission.excludeRules(), rule.getClass()))
                    .collect(Collectors.toList());
        }

        // 2.3 已配置，全部规则
        return rules;
    }
}
