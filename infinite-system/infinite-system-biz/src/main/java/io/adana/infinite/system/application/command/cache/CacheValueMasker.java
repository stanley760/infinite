package io.adana.infinite.system.application.command.cache;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 缓存值预览脱敏：敏感字段值替换为 ***。
 *
 * <p>优先结构化脱敏；JSON 解析失败（如截断内容）时退化为正则脱敏，保证截断预览也不泄露敏感值。
 *
 * @author stanley
 */
public final class CacheValueMasker {

    private static final String MASK = "***";

    private static final Set<String> SENSITIVE_KEYS =
            Set.of(
                    "password",
                    "passwd",
                    "pwd",
                    "oldpassword",
                    "newpassword",
                    "token",
                    "accesstoken",
                    "refreshtoken",
                    "access_token",
                    "refresh_token",
                    "secret",
                    "secretkey",
                    "secret_key",
                    "privatekey",
                    "private_key",
                    "idcard",
                    "idnumber",
                    "id_card",
                    "id_number",
                    "phone",
                    "mobile",
                    "telephone",
                    "bankcard",
                    "bank_card",
                    "cardno",
                    "card_no");

    /** 兜底正则：匹配 "敏感key": "字符串值"（含转义），截断的非法 JSON 也能覆盖 */
    private static final Pattern FALLBACK_PATTERN =
            Pattern.compile(
                    "(?i)(\"(?:"
                            + String.join("|", SENSITIVE_KEYS)
                            + ")\"\\s*:\\s*)\"(?:[^\"\\\\]|\\\\.)*\"");

    private CacheValueMasker() {}

    public static String mask(String json) {
        if (json == null || json.isEmpty()) {
            return json;
        }
        try {
            Object parsed = JSON.parse(json);
            maskRecursive(parsed);
            return JSON.toJSONString(parsed);
        } catch (Exception e) {
            return FALLBACK_PATTERN.matcher(json).replaceAll("$1\"" + MASK + "\"");
        }
    }

    private static void maskRecursive(Object node) {
        if (node instanceof JSONObject obj) {
            for (String key : obj.keySet()) {
                if (SENSITIVE_KEYS.contains(key.toLowerCase())) {
                    obj.put(key, MASK);
                } else {
                    maskRecursive(obj.get(key));
                }
            }
        } else if (node instanceof JSONArray array) {
            for (Object item : array) {
                maskRecursive(item);
            }
        }
    }
}
