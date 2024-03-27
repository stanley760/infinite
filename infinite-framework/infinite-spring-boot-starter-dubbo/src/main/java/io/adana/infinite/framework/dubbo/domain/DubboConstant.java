package io.adana.infinite.framework.dubbo.domain;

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
}
