package io.adana.infinite.gateway.utils;

/**
 * @author stanley
 * @version 1.0
 * @description
 * @date 2026-06-26 15:23
 */
public class NetUtil {

    private static final String UNKNOWN = "unknown";

    private NetUtil() {}

    /**
     * 判断 IP 是否为 unknown/null/空字符串。
     *
     * @param ip IP 地址
     * @return 如果是 unknown/null/空则返回 true
     */
    public static boolean isUnknownIp(String ip) {
        return ip == null || ip.isEmpty() || UNKNOWN.equalsIgnoreCase(ip);
    }

    /**
     * 处理多级反向代理场景下的 IP。
     *
     * <p>X-Forwarded-For 可能是 {@code "ip1,ip2,ip3"} 格式，逐级检查取第一个非 unknown 的 IP。 替代 hutool 的 {@code
     * cn.hutool.core.net.NetUtil.getMultistageReverseProxyIp()}，不引入额外依赖。
     *
     * @param ip 可能包含多级代理的 IP 字符串
     * @return 第一个有效的 IP 地址
     */
    public static String getMultistageReverseProxyIp(String ip) {
        if (ip != null && ip.contains(",")) {
            for (String subIp : ip.split(",")) {
                subIp = subIp.trim();
                if (!isUnknownIp(subIp)) {
                    return subIp;
                }
            }
        }
        return ip;
    }
}
