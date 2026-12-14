package io.adana.infinite.system.application.command.tenant;

import static io.adana.infinite.system.common.exception.TenantException.TENANT_CODE_EXISTS;
import static io.adana.infinite.system.common.exception.TenantException.TENANT_CODE_INVALID;
import static io.adana.infinite.system.common.exception.TenantException.TENANT_IS_SYSTEM;
import static io.adana.infinite.system.common.exception.TenantException.TENANT_NAME_EXISTS;
import static io.adana.infinite.system.common.exception.TenantException.TENANT_PACKAGE_IN_USE;
import static io.adana.infinite.system.common.exception.TenantException.TENANT_PACKAGE_NAME_EXISTS;
import static io.adana.infinite.system.common.exception.TenantException.TENANT_PACKAGE_NOT_EXISTS;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.web.utils.TenantUtils;
import io.adana.infinite.system.application.command.tenant.query.TenantQueryHandler;
import io.adana.infinite.system.domain.model.aggregate.Role;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.entity.RoleMenu;
import io.adana.infinite.system.domain.model.entity.UserRole;
import io.adana.infinite.system.domain.repository.RoleMenuRepository;
import io.adana.infinite.system.domain.repository.RoleRepository;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.domain.repository.UserRoleRepository;
import io.adana.infinite.system.domain.service.UserDomainService;
import io.adana.infinite.system.dto.enums.DataScopeEnum;
import io.adana.infinite.system.dto.enums.RoleTypeEnum;
import io.adana.infinite.system.dto.enums.TenantRegisterTypeEnum;
import io.adana.infinite.system.infrastructure.mapper.TenantMapper;
import io.adana.infinite.system.infrastructure.mapper.TenantPackageMapper;
import io.adana.infinite.system.infrastructure.persistence.tenant.TenantEntity;
import io.adana.infinite.system.infrastructure.persistence.tenant.TenantPackageEntity;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantCreateReqVO;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantPackageReqVO;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantUpdateReqVO;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantUpdateStatusReqVO;
import java.time.LocalDate;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * CQRS 命令端 — 平台侧的租户与套餐管理
 *
 * <p>租户表和套餐表是全局表，读写都在 {@link TenantUtils#executeIgnore} 中执行； 新租户下的管理员账号、角色等数据则在 {@link
 * TenantUtils#execute} 中以新租户身份写入。
 *
 * <p>写接口仅限系统租户的成员，且需拥有对应的权限标识（由 Controller 上的 {@code @PreAuthorize} 保证）。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TenantCommandHandler {

    /** 新建租户未指定过期时间时的默认有效期（年） */
    private static final int DEFAULT_VALIDITY_YEARS = 1;

    /** 创建租户时自动建立的管理员角色名称 */
    private static final String TENANT_ADMIN_ROLE_NAME = "租户管理员";

    private final TenantMapper tenantMapper;
    private final TenantPackageMapper tenantPackageMapper;
    private final TenantQueryHandler tenantQueryHandler;
    private final SystemTenantPolicy systemTenantPolicy;
    private final UserDomainService userDomainService;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RoleMenuRepository roleMenuRepository;
    private final UserRoleRepository userRoleRepository;

    // ============ 租户 ============

    /**
     * 创建租户
     *
     * <p>同一事务内：写入租户 → 在新租户下创建管理员账号 → 创建「租户管理员」角色并授予套餐内的全部菜单 → 把角色分配给管理员。
     *
     * @return 租户编号
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handleCreate(TenantCreateReqVO reqVO) {
        systemTenantPolicy.assertTenantFeatureEnabled();

        // 1. 校验：编码合法且唯一、名称唯一，套餐可用
        String code = TenantQueryHandler.normalizeCode(reqVO.getCode());
        Asserts.isTrue(TenantQueryHandler.isCodeValid(code)).throwException(TENANT_CODE_INVALID);
        Asserts.isTrue(countTenantsBy("code", code) == 0).throwException(TENANT_CODE_EXISTS);
        assertTenantNameUnique(reqVO.getName(), null);
        TenantPackageEntity pkg = validatePackage(reqVO.getPackageId());

        // 2. 写入租户（全局表）
        TenantEntity tenant = new TenantEntity();
        tenant.setName(reqVO.getName().trim());
        tenant.setCode(code);
        tenant.setContactName(reqVO.getContactName().trim());
        tenant.setContactMobile(reqVO.getContactMobile());
        tenant.setPackageId(pkg.getId());
        tenant.setStatus(CommonStatusEnum.ENABLE.getStatus());
        tenant.setExpireTime(
                reqVO.getExpireTime() != null
                        ? reqVO.getExpireTime().atStartOfDay()
                        : LocalDate.now().plusYears(DEFAULT_VALIDITY_YEARS).atStartOfDay());
        tenant.setAccountCount(reqVO.getAccountCount());
        tenant.setRegisterType(
                reqVO.getRegisterType() != null
                        ? reqVO.getRegisterType()
                        : TenantRegisterTypeEnum.CLOSED.getCode());
        TenantUtils.executeIgnore(() -> tenantMapper.insert(tenant));

        // 3. 以新租户身份创建管理员账号与管理员角色
        Long tenantId = tenant.getId();
        TenantUtils.execute(
                tenantId,
                () ->
                        initTenantAdmin(
                                reqVO, pkg.getMenuIds() == null ? Set.of() : pkg.getMenuIds()));
        log.info("[handleCreate] tenantId={}, code={}, packageId={}", tenantId, code, pkg.getId());
        return tenantId;
    }

    /**
     * 更新租户
     *
     * <p>更换套餐后，会把该租户各角色超出新套餐的菜单收回，避免降级套餐后仍保留原套餐的权限。
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean handleUpdate(TenantUpdateReqVO reqVO) {
        systemTenantPolicy.assertTenantFeatureEnabled();
        TenantEntity tenant = tenantQueryHandler.getTenantOrThrow(reqVO.getId());

        boolean systemTenant = isSystemTenant(tenant);
        boolean packageChanged = !Objects.equals(tenant.getPackageId(), reqVO.getPackageId());
        // 系统租户的「系统」身份由套餐编号 0 标识，更换套餐会让它变成普通租户
        Asserts.isTrue(!systemTenant || !packageChanged).throwException(TENANT_IS_SYSTEM);
        assertTenantNameUnique(reqVO.getName(), tenant.getId());
        TenantPackageEntity pkg = validatePackage(reqVO.getPackageId());

        tenant.setName(reqVO.getName().trim());
        tenant.setContactName(reqVO.getContactName().trim());
        tenant.setContactMobile(reqVO.getContactMobile());
        tenant.setPackageId(pkg.getId());
        tenant.setExpireTime(reqVO.getExpireTime().atStartOfDay());
        tenant.setAccountCount(reqVO.getAccountCount());
        tenant.setRegisterType(reqVO.getRegisterType());
        Boolean updated = TenantUtils.executeIgnore(() -> tenantMapper.update(tenant)) > 0;

        if (packageChanged) {
            trimRoleMenusToPackage(
                    tenant.getId(), pkg.getMenuIds() == null ? Set.of() : pkg.getMenuIds());
        }
        log.info(
                "[handleUpdate] tenantId={}, packageId={}, packageChanged={}",
                tenant.getId(),
                pkg.getId(),
                packageChanged);
        return updated;
    }

    /** 启用 / 停用租户；停用后该租户的用户无法登录、无法访问，直至重新启用 */
    public Boolean handleUpdateStatus(TenantUpdateStatusReqVO reqVO) {
        systemTenantPolicy.assertTenantFeatureEnabled();
        TenantEntity tenant = tenantQueryHandler.getTenantOrThrow(reqVO.getId());
        // 系统租户一旦停用，平台自身也无法访问
        boolean disablingSystemTenant =
                isSystemTenant(tenant) && CommonStatusEnum.isDisable(reqVO.getStatus());
        Asserts.isTrue(!disablingSystemTenant).throwException(TENANT_IS_SYSTEM);

        tenant.setStatus(reqVO.getStatus());
        return TenantUtils.executeIgnore(() -> tenantMapper.update(tenant)) > 0;
    }

    /** 删除租户（逻辑删除；租户下的用户、角色等数据保留但不再可用） */
    public Boolean handleDelete(Long id) {
        systemTenantPolicy.assertTenantFeatureEnabled();
        TenantEntity tenant = tenantQueryHandler.getTenantOrThrow(id);
        Asserts.isTrue(!isSystemTenant(tenant)).throwException(TENANT_IS_SYSTEM);

        return TenantUtils.executeIgnore(() -> tenantMapper.deleteById(id) > 0);
    }

    // ============ 租户套餐 ============

    /** 保存套餐：编号为空时创建，否则更新 */
    public Long handleSavePackage(TenantPackageReqVO reqVO) {
        systemTenantPolicy.assertTenantFeatureEnabled();

        // 更新
        if (reqVO.getId() != null) {
            TenantPackageEntity pkg =
                    TenantUtils.executeIgnore(
                            () -> tenantPackageMapper.selectOneById(reqVO.getId()));
            Asserts.isTrue(pkg != null).throwException(TENANT_PACKAGE_NOT_EXISTS);
            Asserts.isTrue(countPackagesByName(reqVO.getName(), pkg.getId()) == 0)
                    .throwException(TENANT_PACKAGE_NAME_EXISTS);
            pkg.setName(reqVO.getName().trim());
            pkg.setRemark(reqVO.getRemark());
            pkg.setMenuIds(reqVO.getMenuIds());
            TenantUtils.executeIgnore(() -> tenantPackageMapper.update(pkg));
            return pkg.getId();
        }

        // 创建
        Asserts.isTrue(countPackagesByName(reqVO.getName(), null) == 0)
                .throwException(TENANT_PACKAGE_NAME_EXISTS);
        TenantPackageEntity pkg = new TenantPackageEntity();
        pkg.setName(reqVO.getName().trim());
        pkg.setStatus(CommonStatusEnum.ENABLE.getStatus());
        pkg.setRemark(reqVO.getRemark());
        pkg.setMenuIds(reqVO.getMenuIds());
        TenantUtils.executeIgnore(() -> tenantPackageMapper.insert(pkg));
        log.info("[handleSavePackage] packageId={}, name={}", pkg.getId(), pkg.getName());
        return pkg.getId();
    }

    /** 删除套餐；仍有租户在使用时不能删除 */
    public Boolean handleDeletePackage(Long id) {
        systemTenantPolicy.assertTenantFeatureEnabled();
        Asserts.isTrue(tenantQueryHandler.countTenantsByPackageId(id) == 0)
                .throwException(TENANT_PACKAGE_IN_USE);
        return TenantUtils.executeIgnore(() -> tenantPackageMapper.deleteById(id) > 0);
    }

    // ============ 私有方法 ============

    /** 在新租户下创建管理员账号、管理员角色及其菜单，并把角色分配给管理员（调用方已切换到新租户上下文） */
    private void initTenantAdmin(TenantCreateReqVO reqVO, Set<Long> menuIds) {
        String nickname =
                reqVO.getAdminNickname() == null || reqVO.getAdminNickname().isBlank()
                        ? reqVO.getAdminUsername()
                        : reqVO.getAdminNickname();

        // 1. 管理员账号
        userDomainService.validateUserUnique(null, reqVO.getAdminUsername(), null, null);
        User admin =
                userDomainService.createUser(
                        reqVO.getAdminUsername(), reqVO.getAdminPassword(), nickname);
        userRepository.save(admin);

        // 2. 管理员角色：系统内置（不可删除、不可停用），数据范围为全部
        Role role = Role.create(Role.TENANT_ADMIN_CODE, TENANT_ADMIN_ROLE_NAME);
        role.setType(RoleTypeEnum.SYSTEM.getType());
        role.setDataScope(DataScopeEnum.ALL);
        role.setDataScopeDeptIds(Collections.emptySet());
        roleRepository.save(role);
        Long roleId = role.getRoleId().getValue();

        // 3. 角色授予套餐内的全部菜单
        if (!menuIds.isEmpty()) {
            List<RoleMenu> roleMenus =
                    menuIds.stream().map(menuId -> new RoleMenu(roleId, menuId)).toList();
            roleMenuRepository.saveBatch(roleMenus);
        }

        // 4. 角色分配给管理员
        userRoleRepository.save(new UserRole(admin.getUserId().getValue(), roleId));
    }

    /** 收回租户内各角色超出套餐的菜单（以该租户身份执行） */
    private void trimRoleMenusToPackage(Long tenantId, Set<Long> allowedMenuIds) {
        TenantUtils.execute(
                tenantId,
                () -> {
                    Set<Long> roleIds =
                            roleRepository.findAll().stream()
                                    .map(role -> role.getRoleId().getValue())
                                    .collect(Collectors.toSet());
                    for (Long roleId : roleIds) {
                        Set<Long> menuIds = roleMenuRepository.findMenuIdsByRoleId(roleId);
                        Set<Long> kept = new HashSet<>(menuIds);
                        kept.retainAll(allowedMenuIds);
                        if (kept.size() == menuIds.size()) {
                            continue;
                        }
                        roleMenuRepository.deleteByRoleId(roleId);
                        if (!kept.isEmpty()) {
                            roleMenuRepository.saveBatch(
                                    kept.stream()
                                            .map(menuId -> new RoleMenu(roleId, menuId))
                                            .toList());
                        }
                    }
                });
    }

    private void assertTenantNameUnique(String name, Long excludeId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("name = ?", name.trim());
        if (excludeId != null) {
            queryWrapper.and("id != ?", excludeId);
        }
        QueryWrapper condition = queryWrapper;
        long count = TenantUtils.executeIgnore(() -> tenantMapper.selectCountByQuery(condition));
        Asserts.isTrue(count == 0).throwException(TENANT_NAME_EXISTS);
    }

    private long countTenantsBy(String column, String value) {
        return TenantUtils.executeIgnore(
                () ->
                        tenantMapper.selectCountByQuery(
                                QueryWrapper.create().where(column + " = ?", value)));
    }

    private long countPackagesByName(String name, Long excludeId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("name = ?", name.trim());
        if (excludeId != null) {
            queryWrapper.and("id != ?", excludeId);
        }
        QueryWrapper condition = queryWrapper;
        return TenantUtils.executeIgnore(() -> tenantPackageMapper.selectCountByQuery(condition));
    }

    /** 套餐必须存在且启用 */
    private TenantPackageEntity validatePackage(Long packageId) {
        TenantPackageEntity pkg = tenantQueryHandler.getPackage(packageId);
        Asserts.isTrue(pkg != null && CommonStatusEnum.isEnable(pkg.getStatus()))
                .throwException(TENANT_PACKAGE_NOT_EXISTS);
        return pkg;
    }

    private static boolean isSystemTenant(TenantEntity tenant) {
        return TenantEntity.PACKAGE_ID_SYSTEM.equals(tenant.getPackageId());
    }
}
