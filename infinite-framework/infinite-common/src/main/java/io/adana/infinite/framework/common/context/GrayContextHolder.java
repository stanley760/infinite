package io.adana.infinite.framework.common.context;

import com.alibaba.ttl.TransmittableThreadLocal;

/**
 * 灰度上下文 Holder
 *
 * <p>保存当前请求链路的灰度版本/标签。Web 入口（GrayContextWebFilter）与 Dubbo Provider
 * （ContextPropagationProviderFilter）负责写入，Dubbo Consumer（ContextPropagationConsumerFilter） 负责读取并附加到
 * invocation。
 *
 * @author stanley
 */
public class GrayContextHolder {

    private static final ThreadLocal<String> GRAY_VERSION = new TransmittableThreadLocal<>();

    private static final ThreadLocal<String> GRAY_TAG = new TransmittableThreadLocal<>();

    public static String getGrayVersion() {
        return GRAY_VERSION.get();
    }

    public static void setGrayVersion(String grayVersion) {
        GRAY_VERSION.set(grayVersion);
    }

    public static String getGrayTag() {
        return GRAY_TAG.get();
    }

    public static void setGrayTag(String grayTag) {
        GRAY_TAG.set(grayTag);
    }

    public static void clear() {
        GRAY_VERSION.remove();
        GRAY_TAG.remove();
    }
}
