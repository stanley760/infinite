package io.adana.infinite.gateway.gray;

import static org.junit.jupiter.api.Assertions.*;

import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 校验 Nacos 规则 JSON 与 GrayRule 模型的反序列化契约 */
class GrayRuleJsonParseTest {

    @Test
    void parse_typicalRuleJson() {
        String json =
                """
                [
                  {
                    "serviceId": "infinite-system",
                    "enabled": true,
                    "fallback": "STRICT",
                    "versions": [
                      {"version": "v1", "weight": 90},
                      {"version": "v2", "weight": 10}
                    ],
                    "forceRules": [
                      {"headerName": "x-user-id", "headerValues": ["1"], "version": "v2"}
                    ]
                  }
                ]
                """;

        List<GrayRule> rules = JacksonUtil.parseToList(json, GrayRule.class);
        assertEquals(1, rules.size());
        GrayRule rule = rules.get(0);
        assertEquals("infinite-system", rule.getServiceId());
        assertTrue(rule.isStrict());
        assertEquals(2, rule.getVersions().size());
        assertEquals("v2", rule.getVersions().get(1).getVersion());
        assertEquals(10, rule.getVersions().get(1).getWeight());
        assertEquals("x-user-id", rule.getForceRules().get(0).getHeaderName());
    }

    @Test
    void parse_minimalRuleJson_defaultsApplied() {
        String json =
                """
                [{"serviceId": "infinite-infrabase"}]
                """;

        List<GrayRule> rules = JacksonUtil.parseToList(json, GrayRule.class);
        GrayRule rule = rules.get(0);
        assertTrue(rule.isEnabled());
        assertFalse(rule.isStrict()); // fallback 默认 ALL
        assertNull(rule.getVersions());
    }
}
