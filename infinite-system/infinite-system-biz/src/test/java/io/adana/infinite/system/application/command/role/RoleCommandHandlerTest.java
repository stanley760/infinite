package io.adana.infinite.system.application.command.role;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.system.application.command.tenant.SystemTenantPolicy;
import io.adana.infinite.system.domain.exception.RoleDomainException;
import io.adana.infinite.system.domain.model.aggregate.Role;
import io.adana.infinite.system.domain.model.valueobject.RoleId;
import io.adana.infinite.system.domain.repository.RoleRepository;
import io.adana.infinite.system.dto.enums.RoleTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** 创建角色的系统保留项：系统管理员编码与系统内置类型仅系统租户可以创建 */
class RoleCommandHandlerTest {

    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final SystemTenantPolicy systemTenantPolicy = mock(SystemTenantPolicy.class);
    private final RoleCommandHandler handler =
            new RoleCommandHandler(roleRepository, systemTenantPolicy);

    @BeforeEach
    void setUp() {
        when(roleRepository.save(any(Role.class)))
                .thenAnswer(
                        inv -> {
                            inv.getArgument(0, Role.class).assignId(new RoleId(11L));
                            return true;
                        });
    }

    @Test
    void nonSystemTenant_cannotCreateSystemAdminRole() {
        when(systemTenantPolicy.isSystemTenantMember()).thenReturn(false);

        ServerException e =
                assertThrows(
                        ServerException.class,
                        () -> handler.handleCreate(command("super_admin", RoleTypeEnum.CUSTOM)));

        assertEquals(RoleDomainException.ROLE_CODE_RESERVED.getCode(), e.getCode());
        verify(roleRepository, never()).save(any(Role.class));
    }

    @Test
    void nonSystemTenant_cannotCreateSystemRole() {
        when(systemTenantPolicy.isSystemTenantMember()).thenReturn(false);

        ServerException e =
                assertThrows(
                        ServerException.class,
                        () -> handler.handleCreate(command("ops_admin", RoleTypeEnum.SYSTEM)));

        assertEquals(RoleDomainException.ROLE_TYPE_NOT_ALLOWED.getCode(), e.getCode());
        verify(roleRepository, never()).save(any(Role.class));
    }

    @Test
    void nonSystemTenant_canCreateOrdinaryRole() {
        when(systemTenantPolicy.isSystemTenantMember()).thenReturn(false);

        // 租户管理由权限标识控制，platform_system 之类的编码不再是保留编码
        assertEquals(11L, handler.handleCreate(command("platform_system", RoleTypeEnum.CUSTOM)));
        assertEquals(11L, handler.handleCreate(command("ops_admin", RoleTypeEnum.CUSTOM)));
    }

    @Test
    void systemTenant_canCreateSystemAdminAndSystemRole() {
        when(systemTenantPolicy.isSystemTenantMember()).thenReturn(true);

        assertEquals(11L, handler.handleCreate(command("SUPER_ADMIN", RoleTypeEnum.SYSTEM)));
    }

    private static RoleCreateCommand command(String code, RoleTypeEnum type) {
        RoleCreateCommand command = new RoleCreateCommand();
        command.setCode(code);
        command.setName("角色");
        command.setType(type.getType());
        return command;
    }
}
