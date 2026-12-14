package io.adana.infinite.system.application.command.tenant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import io.adana.infinite.framework.common.context.TenantContextHolder;
import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.system.application.command.tenant.query.TenantQueryHandler;
import io.adana.infinite.system.common.exception.TenantException;
import io.adana.infinite.system.domain.model.aggregate.Role;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.entity.RoleMenu;
import io.adana.infinite.system.domain.model.entity.UserRole;
import io.adana.infinite.system.domain.model.valueobject.RoleId;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.RoleMenuRepository;
import io.adana.infinite.system.domain.repository.RoleRepository;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.domain.repository.UserRoleRepository;
import io.adana.infinite.system.domain.service.UserDomainService;
import io.adana.infinite.system.infrastructure.mapper.TenantMapper;
import io.adana.infinite.system.infrastructure.mapper.TenantPackageMapper;
import io.adana.infinite.system.infrastructure.persistence.tenant.TenantEntity;
import io.adana.infinite.system.infrastructure.persistence.tenant.TenantPackageEntity;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantCreateReqVO;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantPackageReqVO;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantUpdateReqVO;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantUpdateStatusReqVO;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** 平台侧租户 / 套餐管理：创建租户、系统租户保护、套餐变更与删除 */
class TenantCommandHandlerTest {

    private static final long NEW_TENANT_ID = 900L;
    private static final long ADMIN_USER_ID = 100L;
    private static final long ADMIN_ROLE_ID = 7L;

    private final TenantMapper tenantMapper = mock(TenantMapper.class);
    private final TenantPackageMapper tenantPackageMapper = mock(TenantPackageMapper.class);
    private final SystemTenantPolicy systemTenantPolicy = mock(SystemTenantPolicy.class);
    private final UserDomainService userDomainService = mock(UserDomainService.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final RoleMenuRepository roleMenuRepository = mock(RoleMenuRepository.class);
    private final UserRoleRepository userRoleRepository = mock(UserRoleRepository.class);

    private final TenantQueryHandler tenantQueryHandler = new TenantQueryHandler();
    private final TenantCommandHandler handler =
            new TenantCommandHandler(
                    tenantMapper,
                    tenantPackageMapper,
                    tenantQueryHandler,
                    systemTenantPolicy,
                    userDomainService,
                    userRepository,
                    roleRepository,
                    roleMenuRepository,
                    userRoleRepository);

    /** 用户、角色等租户内数据写入时所在的租户上下文 */
    private final AtomicReference<Long> contextTenantId = new AtomicReference<>();

    private final AtomicReference<Boolean> contextIgnored = new AtomicReference<>();

    private final List<RoleMenu> savedRoleMenus = new ArrayList<>();

    @BeforeEach
    void setUp() {
        org.springframework.test.util.ReflectionTestUtils.setField(
                tenantQueryHandler, "tenantMapper", tenantMapper);
        org.springframework.test.util.ReflectionTestUtils.setField(
                tenantQueryHandler, "tenantPackageMapper", tenantPackageMapper);

        // 租户插入后回填主键
        when(tenantMapper.insert(any(TenantEntity.class)))
                .thenAnswer(
                        inv -> {
                            inv.getArgument(0, TenantEntity.class).setId(NEW_TENANT_ID);
                            return 1;
                        });

        // 可用套餐：菜单 1、2
        TenantPackageEntity pkg = new TenantPackageEntity();
        pkg.setId(1L);
        pkg.setStatus(CommonStatusEnum.ENABLE.getStatus());
        pkg.setMenuIds(Set.of(1L, 2L));
        when(tenantPackageMapper.selectOneById(1L)).thenReturn(pkg);

        // 管理员账号：记录写入时的租户上下文
        User admin = mock(User.class);
        when(admin.getUserId()).thenReturn(new UserId(ADMIN_USER_ID));
        when(userDomainService.createUser(anyString(), anyString(), anyString())).thenReturn(admin);
        when(userRepository.save(any(User.class)))
                .thenAnswer(
                        inv -> {
                            captureContext();
                            return true;
                        });
        // 管理员角色：回填主键
        when(roleRepository.save(any(Role.class)))
                .thenAnswer(
                        inv -> {
                            inv.getArgument(0, Role.class).assignId(new RoleId(ADMIN_ROLE_ID));
                            return true;
                        });
        when(roleMenuRepository.saveBatch(anyList()))
                .thenAnswer(
                        inv -> {
                            captureContext();
                            savedRoleMenus.addAll(inv.getArgument(0));
                            return true;
                        });
        when(userRoleRepository.save(any(UserRole.class)))
                .thenAnswer(
                        inv -> {
                            captureContext();
                            return true;
                        });
    }

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    // ============ 创建租户 ============

    @Test
    void handleCreate_createsTenantThenAdminInsideNewTenant() {
        TenantContextHolder.setTenantId(0L);
        TenantCreateReqVO reqVO = createReqVO("acme");

        Long tenantId = handler.handleCreate(reqVO);

        assertEquals(NEW_TENANT_ID, tenantId);

        // 租户写入全局表：关闭租户条件，且仍在操作者自己的租户上下文中
        ArgumentCaptor<TenantEntity> tenantCaptor = ArgumentCaptor.forClass(TenantEntity.class);
        verify(tenantMapper).insert(tenantCaptor.capture());
        TenantEntity tenant = tenantCaptor.getValue();
        assertEquals("acme", tenant.getCode());
        assertEquals(1L, tenant.getPackageId());
        assertEquals(CommonStatusEnum.ENABLE.getStatus(), tenant.getStatus());

        // 管理员账号、角色菜单、用户角色都以新租户身份写入
        assertEquals(NEW_TENANT_ID, contextTenantId.get());
        assertEquals(false, contextIgnored.get());
        ArgumentCaptor<UserRole> userRoleCaptor = ArgumentCaptor.forClass(UserRole.class);
        verify(userRoleRepository).save(userRoleCaptor.capture());
        assertEquals(ADMIN_USER_ID, userRoleCaptor.getValue().getUserId());
        assertEquals(ADMIN_ROLE_ID, userRoleCaptor.getValue().getRoleId());

        // 管理员角色拥有套餐内的全部菜单，且为系统内置角色
        ArgumentCaptor<Role> roleCaptor = ArgumentCaptor.forClass(Role.class);
        verify(roleRepository).save(roleCaptor.capture());
        assertEquals(Role.TENANT_ADMIN_CODE, roleCaptor.getValue().getCode());
        assertTrue(roleCaptor.getValue().isSystemRole());
        assertEquals(Set.of(1L, 2L), menuIdsOf(savedRoleMenus));
        assertTrue(savedRoleMenus.stream().allMatch(rm -> rm.getRoleId() == ADMIN_ROLE_ID));

        // 结束后租户上下文恢复为原值
        assertEquals(0L, TenantContextHolder.getTenantId());
    }

    @Test
    void handleCreate_rejectsReservedCode() {
        TenantCreateReqVO reqVO = createReqVO("www");

        ServerException e = assertThrows(ServerException.class, () -> handler.handleCreate(reqVO));

        assertEquals(TenantException.TENANT_CODE_INVALID.getCode(), e.getCode());
        verify(tenantMapper, never()).insert(any(TenantEntity.class));
    }

    @Test
    void handleCreate_rejectsDuplicateCode() {
        when(tenantMapper.selectCountByQuery(any())).thenReturn(1L);

        ServerException e =
                assertThrows(
                        ServerException.class, () -> handler.handleCreate(createReqVO("acme")));

        assertEquals(TenantException.TENANT_CODE_EXISTS.getCode(), e.getCode());
        verify(tenantMapper, never()).insert(any(TenantEntity.class));
    }

    @Test
    void handleCreate_rejectsDisabledPackage() {
        TenantPackageEntity disabled = new TenantPackageEntity();
        disabled.setId(1L);
        disabled.setStatus(CommonStatusEnum.DISABLE.getStatus());
        when(tenantPackageMapper.selectOneById(1L)).thenReturn(disabled);

        ServerException e =
                assertThrows(
                        ServerException.class, () -> handler.handleCreate(createReqVO("acme")));

        assertEquals(TenantException.TENANT_PACKAGE_NOT_EXISTS.getCode(), e.getCode());
    }

    @Test
    void handleCreate_rejectedWhenTenantFeatureDisabled() {
        // 未开启租户功能时，新租户下的账号无法正确归属租户，直接拒绝
        TenantCommandHandler handlerWithRealPolicy =
                new TenantCommandHandler(
                        tenantMapper,
                        tenantPackageMapper,
                        tenantQueryHandler,
                        new SystemTenantPolicy(tenantQueryHandler),
                        userDomainService,
                        userRepository,
                        roleRepository,
                        roleMenuRepository,
                        userRoleRepository);
        io.adana.infinite.framework.common.domain.po.TenantProperties disabled =
                new io.adana.infinite.framework.common.domain.po.TenantProperties();
        disabled.setEnable(false);
        org.springframework.test.util.ReflectionTestUtils.setField(
                tenantQueryHandler, "tenantProperties", disabled);

        ServerException e =
                assertThrows(
                        ServerException.class,
                        () -> handlerWithRealPolicy.handleCreate(createReqVO("acme")));

        assertEquals(TenantException.TENANT_FEATURE_DISABLED.getCode(), e.getCode());
        verify(tenantMapper, never()).insert(any(TenantEntity.class));
    }

    // ============ 更新 / 停用 / 删除 ============

    @Test
    void handleUpdate_systemTenantCannotChangePackage() {
        stubTenant(0L, 0L);
        TenantUpdateReqVO reqVO = updateReqVO(0L, 1L);

        ServerException e = assertThrows(ServerException.class, () -> handler.handleUpdate(reqVO));

        assertEquals(TenantException.TENANT_IS_SYSTEM.getCode(), e.getCode());
        verify(tenantMapper, never()).update(any(TenantEntity.class));
    }

    @Test
    void handleUpdate_packageChangeTrimsRoleMenusOutsideNewPackage() {
        stubTenant(5L, 2L);
        Role role = Role.create("island_admin", "岛屿管理员");
        role.assignId(new RoleId(ADMIN_ROLE_ID));
        when(roleRepository.findAll()).thenReturn(List.of(role));
        when(roleMenuRepository.findMenuIdsByRoleId(ADMIN_ROLE_ID)).thenReturn(Set.of(1L, 2L, 16L));
        when(tenantMapper.update(any(TenantEntity.class))).thenReturn(1);

        assertTrue(handler.handleUpdate(updateReqVO(5L, 1L)));

        // 菜单 16 不在新套餐内：整个角色的菜单被重写为套餐内的部分
        verify(roleMenuRepository).deleteByRoleId(ADMIN_ROLE_ID);
        assertEquals(Set.of(1L, 2L), menuIdsOf(savedRoleMenus));
        assertEquals(5L, contextTenantId.get());
    }

    @Test
    void handleUpdateStatus_systemTenantCannotBeDisabled() {
        stubTenant(0L, 0L);
        TenantUpdateStatusReqVO reqVO = new TenantUpdateStatusReqVO();
        reqVO.setId(0L);
        reqVO.setStatus(CommonStatusEnum.DISABLE.getStatus());

        ServerException e =
                assertThrows(ServerException.class, () -> handler.handleUpdateStatus(reqVO));

        assertEquals(TenantException.TENANT_IS_SYSTEM.getCode(), e.getCode());
        verify(tenantMapper, never()).update(any(TenantEntity.class));
    }

    @Test
    void handleDelete_systemTenantIsProtected() {
        stubTenant(0L, 0L);

        ServerException e = assertThrows(ServerException.class, () -> handler.handleDelete(0L));

        assertEquals(TenantException.TENANT_IS_SYSTEM.getCode(), e.getCode());
        verify(tenantMapper, never()).deleteById(anyLong());
    }

    @Test
    void handleDelete_removesNormalTenant() {
        stubTenant(5L, 1L);
        when(tenantMapper.deleteById(5L)).thenReturn(1);

        assertTrue(handler.handleDelete(5L));
    }

    // ============ 套餐 ============

    @Test
    void handleDeletePackage_rejectedWhileTenantUsesIt() {
        when(tenantMapper.selectCountByQuery(any())).thenReturn(2L);

        ServerException e =
                assertThrows(ServerException.class, () -> handler.handleDeletePackage(1L));

        assertEquals(TenantException.TENANT_PACKAGE_IN_USE.getCode(), e.getCode());
        verify(tenantPackageMapper, never()).deleteById(anyLong());
    }

    @Test
    void handleSavePackage_updateRewritesMenus() {
        TenantPackageEntity existing = new TenantPackageEntity();
        existing.setId(1L);
        existing.setName("旧名称");
        when(tenantPackageMapper.selectOneById(1L)).thenReturn(existing);
        TenantPackageReqVO reqVO = new TenantPackageReqVO();
        reqVO.setId(1L);
        reqVO.setName("标准版");
        reqVO.setMenuIds(Set.of(1L, 10L));

        assertEquals(1L, handler.handleSavePackage(reqVO));

        assertEquals("标准版", existing.getName());
        assertEquals(Set.of(1L, 10L), existing.getMenuIds());
        verify(tenantPackageMapper, never()).insert(any(TenantPackageEntity.class));
    }

    // ============ 工具 ============

    private static Set<Long> menuIdsOf(List<RoleMenu> roleMenus) {
        return roleMenus.stream()
                .map(RoleMenu::getMenuId)
                .collect(java.util.stream.Collectors.toSet());
    }

    private void captureContext() {
        contextTenantId.set(TenantContextHolder.getTenantId());
        contextIgnored.set(TenantContextHolder.isIgnore());
    }

    private static TenantCreateReqVO createReqVO(String code) {
        TenantCreateReqVO reqVO = new TenantCreateReqVO();
        reqVO.setCode(code);
        reqVO.setName("Acme 公司");
        reqVO.setContactName("张三");
        reqVO.setPackageId(1L);
        reqVO.setExpireTime(LocalDate.of(2030, 12, 31));
        reqVO.setAccountCount(50);
        reqVO.setRegisterType(1);
        reqVO.setAdminUsername("boss");
        reqVO.setAdminPassword("pass1234");
        return reqVO;
    }

    private static TenantUpdateReqVO updateReqVO(long id, long packageId) {
        TenantUpdateReqVO reqVO = new TenantUpdateReqVO();
        reqVO.setId(id);
        reqVO.setName("Acme 公司");
        reqVO.setContactName("张三");
        reqVO.setPackageId(packageId);
        reqVO.setExpireTime(LocalDate.of(2030, 12, 31));
        reqVO.setAccountCount(50);
        reqVO.setRegisterType(1);
        return reqVO;
    }

    /** 租户：编号、套餐编号（0 = 系统内置租户） */
    private void stubTenant(long id, long packageId) {
        TenantEntity tenant = new TenantEntity();
        tenant.setId(id);
        tenant.setName("租户" + id);
        tenant.setPackageId(packageId);
        tenant.setStatus(CommonStatusEnum.ENABLE.getStatus());
        when(tenantMapper.selectOneById(id)).thenReturn(tenant);
    }
}
