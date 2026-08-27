package io.adana.infinite.gateway.gray;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class GrayRouteResolverTest {

    private final GrayRuleRegistry registry = new GrayRuleRegistry();
    private final GrayRouteResolver resolver = new GrayRouteResolver(registry);

    private GrayRule ruleOf(String fallback, GrayRule.VersionWeight... versions) {
        GrayRule rule = new GrayRule();
        rule.setServiceId("infinite-system");
        rule.setFallback(fallback);
        rule.setVersions(List.of(versions));
        return rule;
    }

    private GrayRule.VersionWeight vw(String version, int weight) {
        GrayRule.VersionWeight v = new GrayRule.VersionWeight();
        v.setVersion(version);
        v.setWeight(weight);
        return v;
    }

    @Test
    void explicitHeaderVersion_highestPriority() {
        registry.refresh(List.of(ruleOf("ALL", vw("v1", 100))));
        HttpHeaders headers = new HttpHeaders();
        headers.set("version", "v9");

        GrayRouteResolver.Decision d = resolver.resolve("infinite-system", headers).orElseThrow();
        assertEquals("v9", d.version());
        assertEquals("header", d.source());
    }

    @Test
    void forceRule_hitsBeforeWeight() {
        GrayRule rule = ruleOf("ALL", vw("v1", 100), vw("v2", 0));
        GrayRule.ForceRule force = new GrayRule.ForceRule();
        force.setHeaderName("x-user-id");
        force.setHeaderValues(List.of("1", "2"));
        force.setVersion("v2");
        rule.setForceRules(List.of(force));
        registry.refresh(List.of(rule));

        HttpHeaders headers = new HttpHeaders();
        headers.set("x-user-id", "1");
        GrayRouteResolver.Decision d = resolver.resolve("infinite-system", headers).orElseThrow();
        assertEquals("v2", d.version());
        assertEquals("force", d.source());
    }

    @Test
    void forceRule_nullHeaderValues_skippedNoNpe() {
        GrayRule rule = ruleOf("ALL", vw("v1", 100));
        GrayRule.ForceRule force = new GrayRule.ForceRule();
        force.setHeaderName("x-user-id");
        force.setHeaderValues(null);
        force.setVersion("v2");
        rule.setForceRules(List.of(force));
        registry.refresh(List.of(rule));

        HttpHeaders headers = new HttpHeaders();
        headers.set("x-user-id", "1");
        // 畸形 force 规则（headerValues 为 null，JSON 笔误）应被跳过，不抛 NPE，降级到权重决策
        GrayRouteResolver.Decision d = resolver.resolve("infinite-system", headers).orElseThrow();
        assertEquals("v1", d.version());
        assertEquals("weight", d.source());
        assertFalse(d.strict());
    }

    @Test
    void forceRule_blankVersion_skippedNoNpe() {
        GrayRule rule = ruleOf("ALL", vw("v1", 100));
        GrayRule.ForceRule force = new GrayRule.ForceRule();
        force.setHeaderName("x-user-id");
        force.setHeaderValues(List.of("1"));
        force.setVersion(null);
        rule.setForceRules(List.of(force));
        registry.refresh(List.of(rule));

        HttpHeaders headers = new HttpHeaders();
        headers.set("x-user-id", "1");
        // 畸形 force 规则（version 缺失，validate 不校验 forceRules 的 version）应被跳过，
        // 不产生 Decision(null, "force") 导致负载均衡处 NPE，降级到权重决策
        GrayRouteResolver.Decision d = resolver.resolve("infinite-system", headers).orElseThrow();
        assertEquals("v1", d.version());
        assertEquals("weight", d.source());
        assertFalse(d.strict());
    }

    @Test
    void weightDistribution_roughlyProportional() {
        registry.refresh(List.of(ruleOf("ALL", vw("v1", 90), vw("v2", 10))));

        int v2Count = 0;
        for (int i = 0; i < 20_000; i++) {
            Optional<GrayRouteResolver.Decision> d =
                    resolver.resolve("infinite-system", new HttpHeaders());
            if (d.isPresent() && "v2".equals(d.get().version())) {
                v2Count++;
            }
        }
        // 期望 10%，容差 ±3%
        assertTrue(v2Count > 20_000 * 0.07 && v2Count < 20_000 * 0.13, "v2 占比异常: " + v2Count);
    }

    @Test
    void noRule_returnsEmpty() {
        assertTrue(resolver.resolve("unknown-service", new HttpHeaders()).isEmpty());
    }

    @Test
    void disabledRule_returnsEmpty() {
        GrayRule rule = ruleOf("ALL", vw("v2", 100));
        rule.setEnabled(false);
        registry.refresh(List.of(rule));
        assertTrue(resolver.resolve("infinite-system", new HttpHeaders()).isEmpty());
    }

    @Test
    void strictFlag_propagatedToDecision() {
        registry.refresh(List.of(ruleOf("STRICT", vw("v2", 100))));
        assertTrue(resolver.resolve("infinite-system", new HttpHeaders()).orElseThrow().strict());
    }
}
