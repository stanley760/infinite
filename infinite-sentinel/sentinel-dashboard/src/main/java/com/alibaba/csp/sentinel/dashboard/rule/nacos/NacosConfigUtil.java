package com.alibaba.csp.sentinel.dashboard.rule.nacos;

/**
 * Nacos 规则存储常量定义
 * dataId 命名需与客户端 application.yml 中的配置完全一致
 */
public final class NacosConfigUtil {

    public static final String GROUP_ID = "SENTINEL_GROUP";

    // dataId 后缀（与 infinite-gateway application.yml 保持一致）
    public static final String FLOW_DATA_ID_POSTFIX         = "-flow-rules";
    public static final String GW_FLOW_DATA_ID_POSTFIX      = "-gw-flow-rules";
    public static final String GW_API_DATA_ID_POSTFIX       = "-gw-api-rules";
    public static final String DEGRADE_DATA_ID_POSTFIX      = "-degrade-rules";
    public static final String PARAM_FLOW_DATA_ID_POSTFIX   = "-param-flow-rules";
    public static final String SYSTEM_DATA_ID_POSTFIX       = "-system-rules";
    public static final String AUTHORITY_DATA_ID_POSTFIX    = "-authority-rules";

    private NacosConfigUtil() {}
}
