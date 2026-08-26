package io.adana.infinite.gateway.gray;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class GrayRuleRegistryTest {

    @Test
    void refresh_validRules_replacedAtomically() {
        GrayRuleRegistry registry = new GrayRuleRegistry();
        GrayRule rule = new GrayRule();
        rule.setServiceId("infinite-system");
        rule.setFallback("STRICT");
        GrayRule.VersionWeight v1 = new GrayRule.VersionWeight();
        v1.setVersion("v1");
        v1.setWeight(90);
        GrayRule.VersionWeight v2 = new GrayRule.VersionWeight();
        v2.setVersion("v2");
        v2.setWeight(10);
        rule.setVersions(Arrays.asList(v1, v2));

        assertEquals(0, registry.refresh(List.of(rule)));
        assertEquals("infinite-system", registry.get("infinite-system").getServiceId());
        assertTrue(registry.get("infinite-system").isStrict());
        assertEquals(1, registry.all().size());
    }

    @Test
    void refresh_invalidRules_discarded() {
        GrayRuleRegistry registry = new GrayRuleRegistry();
        GrayRule noServiceId = new GrayRule(); // 缺 serviceId
        GrayRule negativeWeight = new GrayRule();
        negativeWeight.setServiceId("infinite-system");
        GrayRule.VersionWeight vw = new GrayRule.VersionWeight();
        vw.setVersion("v2");
        vw.setWeight(-1);
        negativeWeight.setVersions(List.of(vw));

        assertEquals(2, registry.refresh(Arrays.asList(noServiceId, negativeWeight)));
        assertNull(registry.get("infinite-system"));
    }

    @Test
    void refresh_duplicateVersion_discarded() {
        GrayRuleRegistry registry = new GrayRuleRegistry();
        GrayRule rule = new GrayRule();
        rule.setServiceId("infinite-system");
        GrayRule.VersionWeight a = new GrayRule.VersionWeight();
        a.setVersion("v2");
        a.setWeight(50);
        GrayRule.VersionWeight b = new GrayRule.VersionWeight();
        b.setVersion("v2");
        b.setWeight(50);
        rule.setVersions(Arrays.asList(a, b));

        assertEquals(1, registry.refresh(List.of(rule)));
        assertNull(registry.get("infinite-system"));
    }

    @Test
    void refresh_emptyList_clearsAll() {
        GrayRuleRegistry registry = new GrayRuleRegistry();
        GrayRule rule = new GrayRule();
        rule.setServiceId("infinite-system");
        registry.refresh(List.of(rule));

        assertEquals(0, registry.refresh(List.of()));
        assertNull(registry.get("infinite-system"));
    }

    @Test
    void refresh_nullElement_discardedNotNpe() {
        GrayRuleRegistry registry = new GrayRuleRegistry();

        assertEquals(1, registry.refresh(Arrays.asList((GrayRule) null)));
        assertNull(registry.get("infinite-system"));
    }

    @Test
    void refresh_replacesPreviousRules() {
        GrayRuleRegistry registry = new GrayRuleRegistry();
        GrayRule a = new GrayRule();
        a.setServiceId("infinite-system");
        registry.refresh(List.of(a));

        GrayRule b = new GrayRule();
        b.setServiceId("infinite-infrabase");
        assertEquals(0, registry.refresh(List.of(b)));
        assertNull(registry.get("infinite-system"));
        assertNotNull(registry.get("infinite-infrabase"));
    }

    @Test
    void get_unknownServiceId_returnsNull() {
        assertNull(new GrayRuleRegistry().get("nope"));
    }

    @Test
    void fallback_defaultIsAll() {
        GrayRule strict = new GrayRule();
        strict.setFallback("strict");
        assertFalse(new GrayRule().isStrict());
        assertTrue(strict.isStrict());
    }
}
