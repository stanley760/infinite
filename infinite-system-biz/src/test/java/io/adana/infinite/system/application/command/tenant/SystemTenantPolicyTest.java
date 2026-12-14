package io.adana.infinite.system.application.command.tenant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import io.adana.infinite.framework.common.context.TenantContextHolder;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.system.application.command.tenant.query.TenantQueryHandler;
import io.adana.infinite.system.common.exception.TenantException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** 系统租户判定：只看当前用户所属的租户，不依赖写死的角色编码 */
class SystemTenantPolicyTest {

    private final TenantQueryHandler tenantQueryHandler = mock(TenantQueryHandler.class);
    private final SystemTenantPolicy policy = new SystemTenantPolicy(tenantQueryHandler);

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    @Test
    void isSystemTenantMember_followsCurrentTenant() {
        when(tenantQueryHandler.isSystemTenant(0L)).thenReturn(true);
        when(tenantQueryHandler.isSystemTenant(5L)).thenReturn(false);

        TenantContextHolder.setTenantId(0L);
        assertTrue(policy.isSystemTenantMember());

        TenantContextHolder.setTenantId(5L);
        assertFalse(policy.isSystemTenantMember());
    }

    @Test
    void assertTenantFeatureEnabled_rejectedWhenDisabled() {
        when(tenantQueryHandler.isTenantEnabled()).thenReturn(false);

        ServerException e =
                assertThrows(ServerException.class, policy::assertTenantFeatureEnabled);

        assertEquals(TenantException.TENANT_FEATURE_DISABLED.getCode(), e.getCode());
    }

    @Test
    void assertTenantFeatureEnabled_passesWhenEnabled() {
        when(tenantQueryHandler.isTenantEnabled()).thenReturn(true);

        assertDoesNotThrow(policy::assertTenantFeatureEnabled);
    }
}
