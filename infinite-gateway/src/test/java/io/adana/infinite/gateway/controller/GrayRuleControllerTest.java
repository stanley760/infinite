package io.adana.infinite.gateway.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.adana.infinite.gateway.gray.GrayProperties;
import io.adana.infinite.gateway.gray.GrayRule;
import io.adana.infinite.gateway.gray.GrayRuleRegistry;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 灰度规则只读查询端点测试
 *
 * @author stanley
 */
class GrayRuleControllerTest {

    @Test
    void listRules_returnsRegistryContent() {
        GrayRuleRegistry registry = new GrayRuleRegistry();
        GrayRule rule = new GrayRule();
        rule.setServiceId("infinite-system");
        registry.refresh(List.of(rule));

        GrayRuleController controller = new GrayRuleController(registry, new GrayProperties());
        List<GrayRule> rules = controller.listRules().collectList().block();

        assertNotNull(rules);
        assertEquals(1, rules.size());
        assertEquals("infinite-system", rules.get(0).getServiceId());
    }
}
