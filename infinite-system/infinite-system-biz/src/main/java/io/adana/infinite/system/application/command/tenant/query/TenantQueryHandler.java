package io.adana.infinite.system.application.command.tenant.query;

import static io.adana.infinite.system.common.exception.TenantException.TENANT_CODE_NOT_FOUND;
import static io.adana.infinite.system.common.exception.TenantException.TENANT_DOMAIN_NOT_FOUND;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.framework.common.context.TenantContextHolder;
import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.framework.common.domain.po.TenantProperties;
import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.common.utils.DateUtil;
import io.adana.infinite.framework.common.utils.collection.CollectionUtil;
import io.adana.infinite.framework.web.utils.TenantUtils;
import io.adana.infinite.system.common.exception.TenantException;
import io.adana.infinite.system.dto.enums.TenantRegisterTypeEnum;
import io.adana.infinite.system.infrastructure.mapper.MenuMapper;
import io.adana.infinite.system.infrastructure.mapper.TenantDomainMapper;
import io.adana.infinite.system.infrastructure.mapper.TenantMapper;
import io.adana.infinite.system.infrastructure.mapper.TenantPackageMapper;
import io.adana.infinite.system.infrastructure.mapper.UserMapper;
import io.adana.infinite.system.infrastructure.persistence.menu.MenuEntity;
import io.adana.infinite.system.infrastructure.persistence.tenant.TenantDomainEntity;
import io.adana.infinite.system.infrastructure.persistence.tenant.TenantEntity;
import io.adana.infinite.system.infrastructure.persistence.tenant.TenantPackageEntity;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantPackageRespVO;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantPageReqVO;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantRespVO;
import jakarta.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;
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

    @Resource private TenantDomainMapper tenantDomainMapper;

    // ============ 登录页租户识别 ============

    /** 租户编码规则：小写字母 / 数字 / 中划线，2-32 位，首尾须为字母或数字 */
    static final Pattern CODE_PATTERN = Pattern.compile("^[a-z0-9][a-z0-9-]{0,30}[a-z0-9]$");

    /** 保留编码：与平台自身的子域名（www / api 等）冲突，不允许租户占用 */
    static final Set<String> RESERVED_CODES =
            Set.of(
                    "www",
                    "api",
                    "admin",
                    "app",
                    "login",
                    "console",
                    "portal",
                    "gateway",
                    "static",
                    "assets",
                    "cdn",
                    "docs",
                    "help",
                    "support",
                    "status",
                    "mail",
                    "smtp",
                    "ftp",
                    "sso",
                    "oauth",
                    "account",
                    "accounts",
                    "register",
                    "signup",
                    "dev",
                    "test",
                    "stage",
                    "staging",
                    "prod");

    /**
     * 规范化租户编码：去空白、转小写
     *
     * @return 规范化后的编码；入参为空时返回 {@code null}
     */
    public static String normalizeCode(String rawCode) {
        if (rawCode == null) {
            return null;
        }
        String code = rawCode.trim().toLowerCase(Locale.ROOT);
        return code.isEmpty() ? null : code;
    }

    /** 编码是否合法（格式合法且非保留词） */
    public static boolean isCodeValid(String code) {
        return code != null
                && CODE_PATTERN.matcher(code).matches()
                && !RESERVED_CODES.contains(code);
    }

    /**
     * 规范化域名：只保留小写主机名（去掉协议、路径、端口、末尾的点）
     *
     * @return 规范化后的域名；入参为空或不是合法主机名时返回 {@code null}
     */
    static String normalizeDomain(String rawDomain) {
        if (rawDomain == null) {
            return null;
        }
        String domain = rawDomain.trim().toLowerCase(Locale.ROOT);
        int scheme = domain.indexOf("://");
        if (scheme >= 0) {
            domain = domain.substring(scheme + 3);
        }
        int slash = domain.indexOf('/');
        if (slash >= 0) {
            domain = domain.substring(0, slash);
        }
        int at = domain.indexOf('@');
        if (at >= 0) {
            domain = domain.substring(at + 1);
        }
        int colon = domain.indexOf(':');
        if (colon >= 0) {
            domain = domain.substring(0, colon);
        }
        while (domain.endsWith(".")) {
            domain = domain.substring(0, domain.length() - 1);
        }
        // IPv6 字面量与超长主机名不可能是租户域名
        return domain.isEmpty() || domain.contains("[") || domain.length() > 253 ? null : domain;
    }

    /**
     * 从子域名中提取租户编码
     *
     * @param domain 已规范化的访问域名
     * @param baseDomain 子域名基域名，如 {@code app.example.com}
     * @return 租户编码；不是基域名的下一级子域名时返回 {@code null}
     */
    static String extractSubdomainCode(String domain, String baseDomain) {
        String base = normalizeDomain(baseDomain);
        if (domain == null || base == null) {
            return null;
        }
        String suffix = "." + base;
        // 仅取紧邻基域名的一级：多级子域名（a.b.base）整体作为编码，会因不合规被拒绝
        return domain.endsWith(suffix) && domain.length() > suffix.length()
                ? domain.substring(0, domain.length() - suffix.length())
                : null;
    }

    /**
     * 登录页租户识别：域名优先，企业代码兜底
     *
     * <p>识别出的租户必须是启用且未到期的，否则抛出对应异常（登录页据此展示停用 / 到期提示）。
     *
     * @param rawCode 企业代码（可空）
     * @param rawDomain 访问域名（可空）
     * @return 租户
     */
    public TenantEntity resolveForLogin(String rawCode, String rawDomain) {
        String code = normalizeCode(rawCode);
        String domain = normalizeDomain(rawDomain);
        TenantEntity tenant = domain == null ? null : getByDomain(domain);
        if (tenant == null && isCodeValid(code)) {
            tenant = getByCode(code);
        }
        Asserts.isFalse(tenant == null)
                .throwException(code != null ? TENANT_CODE_NOT_FOUND : TENANT_DOMAIN_NOT_FOUND);
        validateTenantStatus(tenant);
        return tenant;
    }

    /** 按企业代码识别租户（仅校验存在与格式，不校验状态） */
    public TenantEntity getByCode(String code) {
        if (!isCodeValid(code)) {
            return null;
        }
        return TenantUtils.executeIgnore(
                () -> tenantMapper.selectOneByQuery(QueryWrapper.create().where("code = ?", code)));
    }

    /** 按访问域名识别租户：先精确匹配已绑定域名，再按子域名基域名推导（不校验状态） */
    public TenantEntity getByDomain(String rawDomain) {
        String domain = normalizeDomain(rawDomain);
        if (domain == null) {
            return null;
        }
        TenantDomainEntity binding =
                TenantUtils.executeIgnore(
                        () ->
                                tenantDomainMapper.selectOneByQuery(
                                        QueryWrapper.create().where("domain = ?", domain)));
        if (binding != null) {
            return getTenantIgnoringTenant(binding.getTenantId());
        }
        return getByCode(extractSubdomainCode(domain, getBaseDomain()));
    }

    /** 租户模式下校验指定租户的状态（启用、未到期）；非租户模式或未开启租户时跳过 */
    public void validateTenant(Long tenantId) {
        if (isTenantDisable() || tenantId == null) {
            return;
        }
        validateTenantStatus(getTenantIgnoringTenant(tenantId));
    }

    /**
     * 校验当前租户是否允许自助注册；非租户模式不限制
     *
     * <p>须在注册入口调用：注册接口是免登录的，不能依赖前端隐藏入口。
     */
    public void validateRegisterAllowed() {
        if (isTenantDisable()) {
            return;
        }
        Long tenantId = TenantContextHolder.getTenantId();
        TenantEntity tenant = tenantId == null ? null : getTenantIgnoringTenant(tenantId);
        Asserts.isTrue(tenant == null || TenantRegisterTypeEnum.isOpen(tenant.getRegisterType()))
                .throwException(TenantException.TENANT_REGISTER_CLOSED);
    }

    private String getBaseDomain() {
        return tenantProperties == null ? null : tenantProperties.getBaseDomain();
    }

    private void validateTenantStatus(TenantEntity tenant) {
        Asserts.isFalse(tenant == null).throwException(TenantException.TENANT_NOT_EXISTS);
        Asserts.isFalse(
                        tenant.getStatus().equals(CommonStatusEnum.DISABLE.getStatus()),
                        tenant.getName())
                .throwException(TenantException.TENANT_DISABLE);
        Asserts.isFalse(DateUtil.isExpired(tenant.getExpireTime()), tenant.getName())
                .throwException(TenantException.TENANT_EXPIRE);
    }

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
        validateTenantStatus(getTenant(id));
    }

    public TenantEntity getTenant(Long id) {
        return tenantMapper.selectOneById(id);
    }

    /** 租户功能是否开启（{@code infinite.tenant.enable}） */
    public boolean isTenantEnabled() {
        return !isTenantDisable();
    }

    // ============ 平台侧租户管理（读取） ============

    /**
     * 是否为系统内置租户（套餐编号为 {@link TenantEntity#PACKAGE_ID_SYSTEM}）
     *
     * <p>未开启租户功能时，所有用户都归属系统租户，返回 {@code true}。
     */
    public boolean isSystemTenant(Long tenantId) {
        if (isTenantDisable()) {
            return true;
        }
        if (tenantId == null) {
            return false;
        }
        TenantEntity tenant = getTenantIgnoringTenant(tenantId);
        return tenant != null && TenantEntity.PACKAGE_ID_SYSTEM.equals(tenant.getPackageId());
    }

    /** 按编号读取租户（跨租户读取；不存在返回 {@code null}） */
    public TenantEntity getTenantIgnoringTenant(Long tenantId) {
        if (tenantId == null) {
            return null;
        }
        return TenantUtils.executeIgnore(() -> tenantMapper.selectOneById(tenantId));
    }

    /** 按编号读取租户，不存在则抛出异常（跨租户读取） */
    public TenantEntity getTenantOrThrow(Long tenantId) {
        TenantEntity tenant = getTenantIgnoringTenant(tenantId);
        Asserts.isFalse(tenant == null).throwException(TenantException.TENANT_NOT_EXISTS);
        return tenant;
    }

    /** 分页查询租户（租户表是全局表） */
    public PageResult<TenantRespVO> findTenantPage(TenantPageReqVO reqVO) {
        Page<TenantEntity> page = TenantUtils.executeIgnore(() -> tenantMapper.findPage(reqVO));
        return PageResult.of(page, this::toTenantRespVO);
    }

    /** 读取全部租户套餐（跨租户读取） */
    public List<TenantPackageEntity> getPackageList() {
        return TenantUtils.executeIgnore(
                () -> tenantPackageMapper.selectListByQuery(QueryWrapper.create().orderBy("id")));
    }

    /** 读取租户套餐（跨租户读取；不存在返回 {@code null}） */
    public TenantPackageEntity getPackage(Long packageId) {
        if (packageId == null) {
            return null;
        }
        return TenantUtils.executeIgnore(() -> tenantPackageMapper.selectOneById(packageId));
    }

    /** 统计使用指定套餐的租户数量（跨租户统计） */
    public long countTenantsByPackageId(Long packageId) {
        return TenantUtils.executeIgnore(
                () ->
                        tenantMapper.selectCountByQuery(
                                QueryWrapper.create().where("package_id = ?", packageId)));
    }

    /** 按编号读取租户，不存在则抛出异常（跨租户读取） */
    public TenantRespVO getTenantRespVO(Long tenantId) {
        return toTenantRespVO(getTenantOrThrow(tenantId));
    }

    /** 全部套餐的响应视图（跨租户读取） */
    public List<TenantPackageRespVO> getPackageRespList() {
        return getPackageList().stream()
                .map(
                        pkg -> {
                            TenantPackageRespVO respVO = new TenantPackageRespVO();
                            respVO.setId(pkg.getId());
                            respVO.setName(pkg.getName());
                            respVO.setStatus(pkg.getStatus());
                            respVO.setRemark(pkg.getRemark());
                            respVO.setMenuIds(pkg.getMenuIds());
                            return respVO;
                        })
                .toList();
    }

    private TenantRespVO toTenantRespVO(TenantEntity tenant) {
        TenantRespVO respVO = new TenantRespVO();
        respVO.setId(tenant.getId());
        respVO.setName(tenant.getName());
        respVO.setCode(tenant.getCode());
        respVO.setStatus(tenant.getStatus());
        respVO.setContactName(tenant.getContactName());
        respVO.setContactMobile(tenant.getContactMobile());
        respVO.setPackageId(tenant.getPackageId());
        respVO.setExpireTime(
                tenant.getExpireTime() == null ? null : tenant.getExpireTime().toLocalDate());
        respVO.setAccountCount(tenant.getAccountCount());
        respVO.setRegisterType(tenant.getRegisterType());
        respVO.setSystemTenant(TenantEntity.PACKAGE_ID_SYSTEM.equals(tenant.getPackageId()));
        respVO.setCreateTime(tenant.getCreateTime());
        return respVO;
    }

    private boolean isTenantDisable() {
        return tenantProperties == null || Boolean.FALSE.equals(tenantProperties.getEnable());
    }
}
