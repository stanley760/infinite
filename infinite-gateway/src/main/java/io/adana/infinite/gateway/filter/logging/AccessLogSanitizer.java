package io.adana.infinite.gateway.filter.logging;

import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.http.HttpHeaders;
import org.springframework.util.MultiValueMap;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * 网关访问日志脱敏工具
 *
 * <p>三类脱敏（始终生效，与开关无关）：
 *
 * <ul>
 *   <li>JSON body：递归遮蔽敏感字段值（password/token/secret/captcha/短信与验证码等）
 *   <li>Form body（非 JSON 字符串）：按 {@code key=value} 正则遮蔽敏感参数值
 *   <li>请求/响应头与查询参数：authorization/cookie/login-user 等敏感项遮蔽
 * </ul>
 *
 * <p>所有输出统一截断到 maxBodyLength，防止日志膨胀。
 *
 * @author stanley
 */
final class AccessLogSanitizer {

    /** 敏感字段名（JSON key / form key / query param 通用） */
    private static final Pattern SENSITIVE_KEY =
            Pattern.compile(
                    "(?i)(password|passwd|pwd|secret|credential|token|captcha"
                            + "|sms_?code|verify_?code|verification_?code|auth_?code)");

    /** 敏感请求/响应头 */
    private static final Pattern SENSITIVE_HEADER =
            Pattern.compile("(?i)(authorization|cookie|set-cookie|proxy-authorization|login-user)");

    private static final String MASK = "******";

    private static final String TRUNCATED_SUFFIX = "...(truncated)";

    private AccessLogSanitizer() {}

    /**
     * 脱敏并截断 body（JSON 递归脱敏；form/其他字符串按正则脱敏）
     *
     * @param body 原始 body
     * @param maxLength 截断长度（字符）
     */
    static String sanitizeBody(String body, int maxLength) {
        if (body == null || body.isEmpty()) {
            return body;
        }
        String sanitized;
        String trimmed = body.trim();
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            sanitized = sanitizeJsonBody(body);
        } else {
            sanitized = sanitizeFormBody(body);
        }
        return truncate(sanitized, maxLength);
    }

    /** JSON body：解析为树递归遮蔽敏感字段后序列化；解析失败退回原文（仍有截断兜底） */
    private static String sanitizeJsonBody(String body) {
        try {
            JsonNode root = JacksonUtil.parseTree(body);
            if (root != null && (root.isObject() || root.isArray())) {
                maskNode(root);
                return JacksonUtil.toJsonString(root);
            }
        } catch (Exception ignored) {
            // 非 JSON 或解析失败，走 form 脱敏
        }
        return sanitizeFormBody(body);
    }

    /** 递归遮蔽 JSON 树中的敏感字段（仅叶子值，容器值继续下钻） */
    private static void maskNode(JsonNode node) {
        // 数组：递归处理元素
        if (node.isArray()) {
            for (JsonNode element : node) {
                maskNode(element);
            }
            return;
        }
        // 值节点：无需处理
        if (!node.isObject()) {
            return;
        }
        // 对象：先取属性名快照再改写，避免迭代中修改
        List<String> fieldNames = new ArrayList<>();
        node.properties().forEach(entry -> fieldNames.add(entry.getKey()));
        if (node instanceof ObjectNode objectNode) {
            for (String name : fieldNames) {
                JsonNode child = objectNode.get(name);
                if (child == null) {
                    continue;
                }
                if (child.isObject() || child.isArray()) {
                    maskNode(child);
                } else if (SENSITIVE_KEY.matcher(name).find()) {
                    objectNode.put(name, MASK);
                }
            }
        }
    }

    /** Form/普通字符串：遮蔽 {@code sensitive-key=value} 的值部分（URL 编码的 & 分隔） */
    private static String sanitizeFormBody(String body) {
        // 预编译的 key=value 捕获：敏感 key 后直到 & 或结尾的值整体遮蔽
        Pattern formPattern =
                Pattern.compile(
                        "(?i)((?:password|passwd|pwd|secret|credential|token|captcha"
                                + "|sms_?code|verify_?code|verification_?code|auth_?code)[^=&]*)=[^&]*");
        Matcher matcher = formPattern.matcher(body);
        return matcher.replaceAll("$1=" + MASK);
    }

    /** 请求/响应头脱敏：敏感头值遮蔽，其余保留首值 */
    static Map<String, String> sanitizeHeaders(HttpHeaders headers) {
        Map<String, String> result = new LinkedHashMap<>();
        if (headers == null) {
            return result;
        }
        headers.forEach(
                (name, values) -> {
                    String value = values.isEmpty() ? "" : values.get(0);
                    result.put(name, SENSITIVE_HEADER.matcher(name).find() ? MASK : value);
                });
        return result;
    }

    /** 查询参数脱敏：敏感参数值遮蔽 */
    static Map<String, String> sanitizeQueryParams(MultiValueMap<String, String> params) {
        Map<String, String> result = new LinkedHashMap<>();
        if (params == null) {
            return result;
        }
        params.forEach(
                (name, values) -> {
                    String value = values.isEmpty() ? "" : values.get(0);
                    result.put(name, SENSITIVE_KEY.matcher(name).find() ? MASK : value);
                });
        return result;
    }

    /** 截断到最大长度并追加标记 */
    static String truncate(String text, int maxLength) {
        if (text == null || maxLength <= 0 || text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength) + TRUNCATED_SUFFIX;
    }
}
