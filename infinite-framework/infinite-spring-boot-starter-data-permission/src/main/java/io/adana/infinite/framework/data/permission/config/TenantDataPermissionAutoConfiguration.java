package io.adana.infinite.framework.data.permission.config;

import io.adana.infinite.framework.data.permission.rule.tenant.TenantDataPermissionRule;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;

/**
 * 基于租户的数据权限 AutoConfiguration
 *
 * <p>默认启用，可通过 {@code infinite.data-permission.tenant.enable=false} 禁用。
 *
 * <p>租户 ID 的获取通过 MyBatis-Flex 内置的 {@link com.mybatisflex.core.tenant.TenantManager} 和
 * {@link com.mybatisflex.core.tenant.TenantFactory} 机制。
 *
 * @author stanley
 */
@AutoConfiguration
@ConditionalOnClass(name = "com.mybatisflex.core.tenant.TenantManager")
@ConditionalOnProperty(
        prefix = "infinite.data-permission.tenant",
        name = "enable",
        havingValue = "true"
)
public class TenantDataPermissionAutoConfiguration {

    @Bean
    public TenantDataPermissionRule tenantDataPermissionRule() {
        return new TenantDataPermissionRule();
    }
}
