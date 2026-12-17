package io.adana.infinite.framework.cache.admin.governance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.adana.infinite.framework.cache.admin.governance.CacheGovernancePolicyHolder.Decision;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.common.system.cache.dto.CacheNamespacePolicyDTO;
import io.adana.infinite.framework.common.system.cache.dto.CachePolicyListDTO;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 治理判定逻辑单测：fail-open / OBSERVE / ENFORCE / 审批状态。
 *
 * @author stanley
 */
@SuppressWarnings({"rawtypes", "unchecked"})
class CacheGovernancePolicyHolderTest {

    private CacheManager cacheManager;

    @BeforeEach
    void setUp() {
        cacheManager = mock(CacheManager.class);
        when(cacheManager.getAllCaches()).thenReturn(Map.of());
    }

    private CacheGovernancePolicyHolder holder(boolean enabled) {
        return new CacheGovernancePolicyHolder(enabled, cacheManager);
    }

    private CachePolicyListDTO policy(String mode, Integer status) {
        CacheNamespacePolicyDTO p = new CacheNamespacePolicyDTO();
        p.setGroup("default");
        p.setCacheName("user");
        p.setStatus(status);
        CachePolicyListDTO dto = new CachePolicyListDTO();
        dto.setAppName("app");
        dto.setMode(mode);
        dto.setPolicies(List.of(p));
        return dto;
    }

    @Test
    void failOpenWhenNeverLoaded() {
        CacheGovernancePolicyHolder h = holder(true);
        assertEquals(Decision.ALLOW, h.decide("default", "user"));
        assertEquals(false, h.isActive());
    }

    @Test
    void disabledGovernanceAlwaysAllows() {
        CacheGovernancePolicyHolder h = holder(false);
        h.applyFullState(policy("ENFORCE", CacheGovernancePolicyHolder.STATUS_PENDING));
        assertEquals(Decision.ALLOW, h.decide("default", "user"));
    }

    @Test
    void observeModeViolatesButDoesNotDeny() {
        CacheGovernancePolicyHolder h = holder(true);
        h.applyFullState(policy("OBSERVE", CacheGovernancePolicyHolder.STATUS_PENDING));
        assertEquals(Decision.OBSERVE_VIOLATION, h.decide("default", "user"));
        // 未知命名空间视为未审批：观察模式下同样记违例（批准放行见 approvedAllowsInBothModes）
        assertEquals(Decision.OBSERVE_VIOLATION, h.decide("default", "unknown"));
    }

    @Test
    void enforceModeDeniesUnapproved() {
        CacheGovernancePolicyHolder h = holder(true);
        h.applyFullState(policy("ENFORCE", CacheGovernancePolicyHolder.STATUS_PENDING));
        assertEquals(Decision.DENY, h.decide("default", "user"));
        // 未知命名空间在 ENFORCE 下视为未审批
        assertEquals(Decision.DENY, h.decide("default", "unknown"));
    }

    @Test
    void approvedAllowsInBothModes() {
        for (String mode : new String[] {"OBSERVE", "ENFORCE"}) {
            CacheGovernancePolicyHolder h = holder(true);
            h.applyFullState(policy(mode, CacheGovernancePolicyHolder.STATUS_APPROVED));
            assertEquals(Decision.ALLOW, h.decide("default", "user"));
        }
    }

    @Test
    void rejectedAndDisabledDenyInEnforce() {
        for (int status :
                new int[] {
                    CacheGovernancePolicyHolder.STATUS_REJECTED,
                    CacheGovernancePolicyHolder.STATUS_DISABLED
                }) {
            CacheGovernancePolicyHolder h = holder(true);
            h.applyFullState(policy("ENFORCE", status));
            assertEquals(Decision.DENY, h.decide("default", "user"));
        }
    }

    @Test
    void violationCounterAccumulates() {
        CacheGovernancePolicyHolder h = holder(true);
        h.applyFullState(policy("OBSERVE", CacheGovernancePolicyHolder.STATUS_PENDING));
        h.recordViolation("default", "user");
        h.recordViolation("default", "user");
        assertEquals(2L, h.violationCounts().get("default/user"));
    }
}
