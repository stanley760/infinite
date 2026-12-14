package io.adana.infinite.system.application.command.tenant.query;

import static io.adana.infinite.system.application.command.tenant.query.TenantQueryHandler.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import io.adana.infinite.framework.common.context.TenantContextHolder;
import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import io.adana.infinite.framework.common.domain.po.TenantProperties;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.system.common.exception.TenantException;
import io.adana.infinite.system.infrastructure.mapper.TenantDomainMapper;
import io.adana.infinite.system.infrastructure.mapper.TenantMapper;
import io.adana.infinite.system.infrastructure.persistence.tenant.TenantDomainEntity;
import io.adana.infinite.system.infrastructure.persistence.tenant.TenantEntity;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** 登录页租户识别：编码 / 域名规范化、识别优先级、状态与注册策略校验 */
class TenantQueryHandlerTest {

    private static final LocalDateTime FAR_FUTURE = LocalDateTime.of(2099, 12, 31, 0, 0);

    private final TenantMapper tenantMapper = mock(TenantMapper.class);
    private final TenantDomainMapper tenantDomainMapper = mock(TenantDomainMapper.class);
    private final TenantProperties tenantProperties = new TenantProperties();
    private final TenantQueryHandler handler = new TenantQueryHandler();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(handler, "tenantMapper", tenantMapper);
        ReflectionTestUtils.setField(handler, "tenantDomainMapper", tenantDomainMapper);
        ReflectionTestUtils.setField(handler, "tenantProperties", tenantProperties);
    }

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    // ============ 规范化 ============

    @Test
    void normalizeCode_trimsAndLowercases() {
        assertEquals("acme", normalizeCode("  AcMe "));
        assertNull(normalizeCode(null));
        assertNull(normalizeCode("   "));
    }

    @Test
    void isCodeValid_acceptsOnlySafeCodes() {
        assertTrue(isCodeValid("acme"));
        assertTrue(isCodeValid("acme-corp"));
        assertTrue(isCodeValid("tenant-12"));

        // 至少 2 位、不能以中划线开头 / 结尾、仅小写字母数字中划线
        assertFalse(isCodeValid("a"));
        assertFalse(isCodeValid("-acme"));
        assertFalse(isCodeValid("acme-"));
        assertFalse(isCodeValid("acme_corp"));
        assertFalse(isCodeValid("Acme"));
        assertFalse(isCodeValid("ac me"));
        assertFalse(isCodeValid(null));

        // 保留词不能被租户占用
        assertFalse(isCodeValid("www"));
        assertFalse(isCodeValid("api"));
        assertFalse(isCodeValid("admin"));
    }

    @Test
    void normalizeDomain_keepsHostnameOnly() {
        assertEquals(
                "acme.app.example.com", normalizeDomain("https://Acme.App.Example.com:443/login"));
        assertEquals("login.acme.com", normalizeDomain(" login.acme.com. "));
        assertEquals("login.acme.com", normalizeDomain("user@login.acme.com"));

        assertNull(normalizeDomain(null));
        assertNull(normalizeDomain(""));
        assertNull(normalizeDomain("https://:80/"));
        // IPv6 字面量与超长主机名不可能是租户域名
        assertNull(normalizeDomain("[::1]:9000"));
        assertNull(normalizeDomain("a".repeat(300) + ".com"));
    }

    @Test
    void extractSubdomainCode_takesSingleLabelAboveBaseDomain() {
        assertEquals("acme", extractSubdomainCode("acme.app.example.com", "app.example.com"));
        assertEquals("acme", extractSubdomainCode("acme.app.example.com", " App.Example.com "));

        // 基域名本身、基域名的上一级、多级子域名（整体不合规，会被拒绝）
        assertNull(extractSubdomainCode("app.example.com", "app.example.com"));
        assertNull(extractSubdomainCode("example.com", "app.example.com"));
        assertEquals("a.b", extractSubdomainCode("a.b.app.example.com", "app.example.com"));

        // 未配置基域名时不启用子域名识别
        assertNull(extractSubdomainCode("acme.app.example.com", null));
        assertNull(extractSubdomainCode("acme.app.example.com", ""));
    }

    // ============ 识别优先级 ============

    @Test
    void resolveForLogin_boundDomainWinsOverCode() {
        TenantEntity bound = tenant(1L, "acme", "Acme", CommonStatusEnum.ENABLE.getStatus(), 0);
        TenantEntity other = tenant(2L, "other", "Other", CommonStatusEnum.ENABLE.getStatus(), 0);
        when(tenantDomainMapper.selectOneByQuery(any())).thenReturn(binding(1L));
        when(tenantMapper.selectOneById(1L)).thenReturn(bound);
        when(tenantMapper.selectOneByQuery(any())).thenReturn(other);

        TenantEntity resolved = handler.resolveForLogin("other", "login.acme.com");

        assertSame(bound, resolved);
        verify(tenantMapper, never()).selectOneByQuery(any());
    }

    @Test
    void resolveForLogin_fallsBackToCodeWhenDomainUnbound() {
        TenantEntity acme = tenant(1L, "acme", "Acme", CommonStatusEnum.ENABLE.getStatus(), 0);
        when(tenantDomainMapper.selectOneByQuery(any())).thenReturn(null);
        when(tenantMapper.selectOneByQuery(any())).thenReturn(acme);

        assertSame(acme, handler.resolveForLogin(" ACME ", "localhost"));
    }

    @Test
    void resolveForLogin_derivesCodeFromSubdomainWhenBaseDomainConfigured() {
        tenantProperties.setBaseDomain("app.example.com");
        TenantEntity acme = tenant(1L, "acme", "Acme", CommonStatusEnum.ENABLE.getStatus(), 0);
        when(tenantDomainMapper.selectOneByQuery(any())).thenReturn(null);
        when(tenantMapper.selectOneByQuery(any())).thenReturn(acme);

        assertSame(acme, handler.resolveForLogin(null, "acme.app.example.com"));
    }

    @Test
    void resolveForLogin_unknownCodeOrDomainThrowsNotFound() {
        when(tenantDomainMapper.selectOneByQuery(any())).thenReturn(null);
        when(tenantMapper.selectOneByQuery(any())).thenReturn(null);

        ServerException byCode =
                assertThrows(ServerException.class, () -> handler.resolveForLogin("nobody", null));
        assertEquals(TenantException.TENANT_CODE_NOT_FOUND.getCode(), byCode.getCode());

        ServerException byDomain =
                assertThrows(
                        ServerException.class,
                        () -> handler.resolveForLogin(null, "unknown.example.com"));
        assertEquals(TenantException.TENANT_DOMAIN_NOT_FOUND.getCode(), byDomain.getCode());
    }

    @Test
    void resolveForLogin_malformedCodeIsTreatedAsNotFoundWithoutLookup() {
        ServerException e =
                assertThrows(ServerException.class, () -> handler.resolveForLogin("www", null));

        assertEquals(TenantException.TENANT_CODE_NOT_FOUND.getCode(), e.getCode());
        verifyNoInteractions(tenantMapper, tenantDomainMapper);
    }

    // ============ 状态与注册策略 ============

    @Test
    void resolveForLogin_rejectsDisabledAndExpiredTenant() {
        when(tenantDomainMapper.selectOneByQuery(any())).thenReturn(null);
        when(tenantMapper.selectOneByQuery(any()))
                .thenReturn(tenant(1L, "acme", "Acme", CommonStatusEnum.DISABLE.getStatus(), 0))
                .thenReturn(expiredTenant(2L, "old", "Old"));

        ServerException disabled =
                assertThrows(ServerException.class, () -> handler.resolveForLogin("acme", null));
        assertEquals(TenantException.TENANT_DISABLE.getCode(), disabled.getCode());
        assertTrue(disabled.getMsg().contains("Acme"));

        ServerException expired =
                assertThrows(ServerException.class, () -> handler.resolveForLogin("old", null));
        assertEquals(TenantException.TENANT_EXPIRE.getCode(), expired.getCode());
    }

    @Test
    void validateRegisterAllowed_enforcedPerTenant() {
        tenantProperties.setEnable(true);
        when(tenantMapper.selectOneById(1L))
                .thenReturn(tenant(1L, "acme", "Acme", CommonStatusEnum.ENABLE.getStatus(), 0));
        when(tenantMapper.selectOneById(2L))
                .thenReturn(tenant(2L, "closed", "Closed", CommonStatusEnum.ENABLE.getStatus(), 1));

        TenantContextHolder.setTenantId(1L);
        assertDoesNotThrow(handler::validateRegisterAllowed);

        TenantContextHolder.setTenantId(2L);
        ServerException e = assertThrows(ServerException.class, handler::validateRegisterAllowed);
        assertEquals(TenantException.TENANT_REGISTER_CLOSED.getCode(), e.getCode());
    }

    @Test
    void validateRegisterAllowed_skippedWhenTenantFeatureDisabled() {
        tenantProperties.setEnable(false);
        TenantContextHolder.setTenantId(2L);

        assertDoesNotThrow(handler::validateRegisterAllowed);
        verifyNoInteractions(tenantMapper);
    }

    @Test
    void validateTenant_skippedWhenTenantFeatureDisabledOrNoTenant() {
        tenantProperties.setEnable(false);
        assertDoesNotThrow(() -> handler.validateTenant(1L));

        tenantProperties.setEnable(true);
        assertDoesNotThrow(() -> handler.validateTenant(null));

        verifyNoInteractions(tenantMapper);
    }

    @Test
    void validateTenant_rejectsDisabledTenant() {
        tenantProperties.setEnable(true);
        when(tenantMapper.selectOneById(1L))
                .thenReturn(tenant(1L, "acme", "Acme", CommonStatusEnum.DISABLE.getStatus(), 0));

        ServerException e = assertThrows(ServerException.class, () -> handler.validateTenant(1L));

        assertEquals(TenantException.TENANT_DISABLE.getCode(), e.getCode());
    }

    // ============ 工具 ============

    private static TenantEntity tenant(
            long id, String code, String name, int status, int registerType) {
        TenantEntity tenant = new TenantEntity();
        tenant.setId(id);
        tenant.setCode(code);
        tenant.setName(name);
        tenant.setStatus(status);
        tenant.setRegisterType(registerType);
        tenant.setExpireTime(FAR_FUTURE);
        return tenant;
    }

    private static TenantEntity expiredTenant(long id, String code, String name) {
        TenantEntity tenant = tenant(id, code, name, CommonStatusEnum.ENABLE.getStatus(), 0);
        tenant.setExpireTime(LocalDateTime.of(2000, 1, 1, 0, 0));
        return tenant;
    }

    private static TenantDomainEntity binding(long tenantId) {
        return new TenantDomainEntity().setTenantId(tenantId).setDomain("login.acme.com");
    }
}
