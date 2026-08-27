package io.adana.infinite.framework.common.domain.consts;

/**
 * 灰度发布相关常量
 *
 * <p>网关决策 -> HTTP header -> Dubbo attachment -> provider URL 参数，全链路使用同一套 key。
 *
 * @author stanley
 */
public interface GrayConstants {

    /** 调用方显式指定的灰度版本头（既有行为，优先级最高） */
    String HEADER_VERSION = "version";

    /** 开发者/环境标签头（与 EnvUtil 的 HEADER_TAG 保持一致） */
    String HEADER_TAG = "tag";

    /** 网关灰度决策后注入下游请求头的版本标识，同时作为 Dubbo attachment key 透传 */
    String HEADER_GRAY_VERSION = "x-gray-version";

    /** Dubbo attachment 中的标签 key */
    String ATTACHMENT_GRAY_TAG = "x-gray-tag";

    /** Dubbo provider URL 上的灰度版本参数（dubbo.provider.parameters.gray-version） */
    String DUBBO_PARAM_GRAY_VERSION = "gray-version";
}
