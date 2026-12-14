package io.adana.infinite.system.application.command.tenant;

import io.adana.infinite.framework.common.context.TenantContextHolder;
import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.system.application.command.tenant.query.TenantQueryHandler;
import io.adana.infinite.system.common.exception.TenantException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 系统租户判定
 *
 * <p>「系统租户成员」= 当前登录用户属于系统内置租户（租户的套餐编号为 0）。这是从数据库读出的归属关系，不依赖任何写死的角色编码。
 *
 * <p>租户、套餐、菜单是全局数据，会影响所有租户，因此相关操作只允许系统租户的成员执行。至于系统租户里的哪个账号能做什么，由数据库里的权限数据决定 （用户 → 角色 → 菜单 → 权限标识，即
 * {@code @ss.hasPermission(...)}）；系统管理员（{@code SUPER_ADMIN}）按原有规则通过全部权限校验。
 *
 * <p>用法：{@code @PreAuthorize("@ss.hasPermission('system::tenant:create')
 * and @systemTenant.isSystemTenantMember()")}。
 *
 * <p>未开启租户功能时所有用户都归属系统租户。
 *
 * @author stanley
 */
@Component("systemTenant")
@RequiredArgsConstructor
public class SystemTenantPolicy {

    private final TenantQueryHandler tenantQueryHandler;

    /** 当前登录用户是否属于系统内置租户 */
    public boolean isSystemTenantMember() {
        return tenantQueryHandler.isSystemTenant(TenantContextHolder.getTenantId());
    }

    /** 租户管理的前置校验：租户功能必须开启（未开启时新租户下的账号无法正确归属租户） */
    public void assertTenantFeatureEnabled() {
        Asserts.isTrue(tenantQueryHandler.isTenantEnabled())
                .throwException(TenantException.TENANT_FEATURE_DISABLED);
    }
}
