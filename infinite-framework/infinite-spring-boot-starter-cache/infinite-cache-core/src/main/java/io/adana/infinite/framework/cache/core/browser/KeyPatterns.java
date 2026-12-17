package io.adana.infinite.framework.cache.core.browser;

import java.util.regex.Pattern;

/**
 * key 浏览的公共工具：前缀拼接、通配匹配、游标/限量处理。
 *
 * @author stanley
 */
public final class KeyPatterns {

    private KeyPatterns() {}

    /** 拼接实例前缀与用户匹配段；用户输入永远只能作用于本实例前缀之内 */
    public static String fullPattern(String prefix, String pattern) {
        String p = prefix == null ? "" : prefix;
        if (pattern == null || pattern.isBlank()) {
            return p + "*";
        }
        return p + pattern;
    }

    /** 简易 glob 匹配（* 与 ?），用于本地缓存等无原生 SCAN 的场景 */
    public static boolean matches(String glob, String key) {
        if (glob == null || glob.isEmpty() || glob.equals("*")) {
            return true;
        }
        StringBuilder regex = new StringBuilder();
        for (int i = 0; i < glob.length(); i++) {
            char c = glob.charAt(i);
            switch (c) {
                case '*' -> regex.append(".*");
                case '?' -> regex.append('.');
                default -> regex.append(Pattern.quote(String.valueOf(c)));
            }
        }
        return key != null && key.matches(regex.toString());
    }

    /** 强制单页上限 */
    public static int clampLimit(int limit) {
        if (limit <= 0) {
            return 100;
        }
        return Math.min(limit, CacheKeyBrowser.MAX_LIMIT);
    }

    /** offset 型游标解析（本地缓存/redisson/springdata 使用） */
    public static int parseOffset(String cursor) {
        if (cursor == null || cursor.isBlank()) {
            return 0;
        }
        try {
            return Math.max(0, Integer.parseInt(cursor));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
