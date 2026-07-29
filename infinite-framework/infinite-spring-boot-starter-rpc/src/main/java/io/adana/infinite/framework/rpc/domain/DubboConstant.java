package io.adana.infinite.framework.rpc.domain;

/**
 * @author ywb
 * @description: dubbo constant class
 * @date 2023-10-17 15:54
 * @version 1.0
 */
public class DubboConstant {

    private DubboConstant() {
        // do nothing for it.
    }

    public static final String GROUP = "org.apache.dubbo";

    public static final String NAME = "apache dubbo";

    public static final String UTF_8 = "UTF-8";

    /**
     * 获取 Dubbo 版本号
     *
     * <p>延迟读取系统属性，避免类加载时 {@code -Ddubbo.version} 尚未设置的问题。
     *
     * @return Dubbo 版本号，未设置时返回 "unknown"
     */
    public static String getVersion() {
        return System.getProperty("dubbo.version", "unknown");
    }

    public static final String BANNER_SHOWN = "infinite.banner.shown";
    public static final String BANNER_SHOWN_ANSI_MODE = "infinite.banner.shown.ansi.mode";
    public static final String SITE = "Site";
    public static final String VERSION = "Version";
    public static final String WEB_SITE = "https://io.infinite.ai";
}
