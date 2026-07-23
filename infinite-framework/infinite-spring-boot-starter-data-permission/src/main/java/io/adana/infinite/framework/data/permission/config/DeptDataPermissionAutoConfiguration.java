package io.adana.infinite.framework.data.permission.config;

import io.adana.infinite.framework.common.system.permission.PermissionCommonApi;
import io.adana.infinite.framework.data.permission.rule.dept.DeptDataPermissionRule;
import io.adana.infinite.framework.data.permission.rule.dept.DeptDataPermissionRuleCustomizer;
import io.adana.infinite.security.LoginUser;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;

/**
 * 基于部门的数据权限 AutoConfiguration
 *
 * <p>需要在业务模块中提供 {@link DeptDataPermissionRuleCustomizer} Bean，配置需要数据权限的表-字段映射。
 *
 * <p>使用示例：
 *
 * <pre>{@code
 * @Bean
 * public DeptDataPermissionRuleCustomizer deptCustomizer() {
 *     return rule -> {
 *         rule.addDeptColumn(DeptEntity.class);
 *         rule.addUserColumn(UserEntity.class);
 *     };
 * }
 * }</pre>
 *
 * @author stanley
 */
@AutoConfiguration
@ConditionalOnClass(LoginUser.class)
@ConditionalOnBean(value = {DeptDataPermissionRuleCustomizer.class})
@RequiredArgsConstructor
@Slf4j
public class DeptDataPermissionAutoConfiguration {

    private final ApplicationContext applicationContext;

    @Bean
    public DeptDataPermissionRule deptDataPermissionRule(
            PermissionCommonApi permissionApi,
            @Qualifier("deptDataPermissionRuleCustomizers")
                    List<DeptDataPermissionRuleCustomizer> customizers) {
        // Cloud 专属逻辑：优先使用本地的 PermissionApi 实现类，而不是 Feign 调用
        // 原因：在创建租户时，租户还没创建好，导致 Feign 调用获取数据权限时，报"租户不存在"的错误
        try {
            PermissionCommonApi permissionApiImpl =
                    applicationContext.getBean("permissionApiImpl", PermissionCommonApi.class);
            if (permissionApiImpl != null) {
                permissionApi = permissionApiImpl;
            }
        } catch (Exception ignored) {
            // 忽略，使用原始的 permissionApi
        }

        // 创建 DeptDataPermissionRule 对象
        DeptDataPermissionRule rule = new DeptDataPermissionRule(permissionApi);
        // 补全表配置
        customizers.forEach(customizer -> customizer.customize(rule));
        return rule;
    }
}
