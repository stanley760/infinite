package io.adana.infinite.gateway.gray;

import static org.junit.jupiter.api.Assertions.*;

import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;

/** 校验 Nacos 规则 JSON 与 GrayRule 模型的反序列化契约（含 GrayRuleNacosConfig.parseRules 失败语义） */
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

    @Test
    void parse_wrongShapedJson_throwsNotSwallowed() {
        // JSON 对象而非数组：形状错误必须抛异常，不得被吞成空列表
        assertThrows(
                JacksonException.class,
                () -> GrayRuleNacosConfig.parseRules("{\"serviceId\":123}"));

        // 数组内 weight 非数字：同样必须抛异常
        String badWeight =
                """
                [{"serviceId": "infinite-system", "versions": [{"version": "v1", "weight": "abc"}]}]
                """;
        assertThrows(JacksonException.class, () -> GrayRuleNacosConfig.parseRules(badWeight));
    }

    @Test
    void parse_validArrayJson_parses() {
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

        List<GrayRule> rules = GrayRuleNacosConfig.parseRules(json);
        assertEquals(1, rules.size());
        GrayRule rule = rules.get(0);
        assertEquals("infinite-system", rule.getServiceId());
        assertTrue(rule.isStrict());
        assertEquals(2, rule.getVersions().size());
        assertEquals("v2", rule.getVersions().get(1).getVersion());
        assertEquals(10, rule.getVersions().get(1).getWeight());
        assertEquals("x-user-id", rule.getForceRules().get(0).getHeaderName());
    }
}
