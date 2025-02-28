package io.adana.infinite.framework.rpc.domain;

/**
 * @author ywb
 * @description: dubbo constant class
 * @datetime 2023-10-17 15:54
 * @version: 1.0
 */
public class DubboConstant {

    private DubboConstant() {
        // do nothing for it.
    }

    public static final String VERSION = System.getProperty("dubbo.version");

    public static final String GROUP = "org.apache.dubbo";

    public static final String NAME = "apache dubbo";

    public static final String UTF_8 = "UTF-8";

    public static final String BANNER_SHOWN = "infinite.banner.shown";
    public static final String BANNER_SHOWN_ANSI_MODE = "infinite.banner.shown.ansi.mode";
    public static final String SITE = "Site";
    public static final String WEB_SITE = "https://io.infinite.ai";
}
