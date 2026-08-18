package io.adana.infinite.system.application.command.tenant.query;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.framework.common.context.TenantContextHolder;
import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import io.adana.infinite.framework.common.domain.po.TenantProperties;
import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.common.utils.DateUtil;
import io.adana.infinite.framework.common.utils.collection.CollectionUtil;
import io.adana.infinite.system.common.exception.TenantException;
import io.adana.infinite.system.infrastructure.mapper.MenuMapper;
import io.adana.infinite.system.infrastructure.mapper.TenantMapper;
import io.adana.infinite.system.infrastructure.mapper.TenantPackageMapper;
import io.adana.infinite.system.infrastructure.mapper.UserMapper;
import io.adana.infinite.system.infrastructure.persistence.menu.MenuEntity;
import io.adana.infinite.system.infrastructure.persistence.tenant.TenantEntity;
import io.adana.infinite.system.infrastructure.persistence.tenant.TenantPackageEntity;
import jakarta.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * CQRS 查询端 — 租户查询
 *
 * @author stanley
 * @version 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TenantQueryHandler {

    @Resource private TenantMapper tenantMapper;

    @Resource private UserMapper userMapper;

    @Resource private TenantPackageMapper tenantPackageMapper;

    @Resource private MenuMapper menuMapper;

    @Autowired(required = false)
    private TenantProperties tenantProperties;

    /** 校验当前租户的账号配额（创建用户时调用） 配合 @TenantIgnore 使用时需手动传入 tenantId */
    public void validateTenantUserQuota() {
        if (isTenantDisable()) {
            return;
        }
        Long tenantId = TenantContextHolder.getTenantId();
        TenantEntity tenant = getTenant(tenantId);
        if (tenant == null) {
            return; // 租户不存在由 validTenant 兜底
        }
        // 系统租户不限配额（参考 yudao 的 isSystemTenant 逻辑）
        if (TenantEntity.PACKAGE_ID_SYSTEM.equals(tenant.getPackageId())) {
            return;
        }
        // 当前租户下用户数（TenantManager 自动追加 WHERE tenant_id = ?）
        // todo 后续可以改为redis计数方式
        QueryWrapper query = QueryWrapper.create().limit(tenant.getAccountCount(), 1);
        boolean overflow = userMapper.selectCountByQuery(query) > 0;
        Asserts.isTrue(overflow, tenant.getName())
                .throwException(TenantException.TENANT_USER_COUNT_MAX);
    }

    /**
     * 在当前租户的菜单范围内执行逻辑。
     *
     * <p>系统租户（{@link TenantEntity#PACKAGE_ID_SYSTEM}）为全量菜单；普通租户为套餐菜单。用于：菜单列表过滤、 角色分配菜单防越权。
     *
     * <p>非租户模式（{@link #isTenantDisable()} 为 true）直接跳过，回调不执行。
     *
     * @param handler 接收当前租户可用菜单编号集合（不可变副本），在回调内可对其自身集合做 removeIf 过滤
     */
    public void handleTenantMenu(Consumer<Set<Long>> handler) {
        // ① 租户功能禁用，跳过
        if (isTenantDisable()) {
            return;
        }
        Long tenantId = TenantContextHolder.getTenantId();
        TenantEntity tenant = getTenant(tenantId);
        if (tenant == null) {
            return; // 租户不存在由 validTenant 兜底
        }
        // ② 系统租户：菜单全量；普通租户：取套餐菜单
        Set<Long> menuIds;
        if (TenantEntity.PACKAGE_ID_SYSTEM.equals(tenant.getPackageId())) {
            List<MenuEntity> allMenus = menuMapper.selectAll();
            menuIds = CollectionUtil.convertSet(allMenus, MenuEntity::getId);
        } else {
            TenantPackageEntity pkg = tenantPackageMapper.selectOneById(tenant.getPackageId());
            menuIds =
                    pkg != null && pkg.getMenuIds() != null
                            ? pkg.getMenuIds()
                            : Collections.emptySet();
        }
        // ③ 传不可变副本，防止 handler 污染实体 menuIds（避免 MyBatis-Flex 一级缓存风险）
        handler.accept(Collections.unmodifiableSet(menuIds));
    }

    /**
     * 获得所有租户
     *
     * @return 租户编号数组
     */
    public List<Long> getTenantIdList() {
        List<TenantEntity> tenants = tenantMapper.selectAll();
        return CollectionUtil.convertList(tenants, TenantEntity::getId);
    }

    /**
     * 校验租户是否合法
     *
     * @param id 租户编号
     */
    public void validTenant(Long id) {
        TenantEntity tenant = getTenant(id);

        Asserts.isFalse(tenant == null).throwException(TenantException.TENANT_NOT_EXISTS);

        Asserts.isFalse(
                        tenant.getStatus().equals(CommonStatusEnum.DISABLE.getStatus()),
                        tenant.getName())
                .throwException(TenantException.TENANT_DISABLE);

        Asserts.isFalse(DateUtil.isExpired(tenant.getExpireTime()), tenant.getName())
                .throwException(TenantException.TENANT_EXPIRE);
    }

    public TenantEntity getTenant(Long id) {
        return tenantMapper.selectOneById(id);
    }

    private boolean isTenantDisable() {
        return tenantProperties == null || Boolean.FALSE.equals(tenantProperties.getEnable());
    }
}
