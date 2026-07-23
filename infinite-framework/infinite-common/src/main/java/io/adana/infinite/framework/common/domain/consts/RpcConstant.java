package io.adana.infinite.framework.common.domain.consts;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2026/02/26 11:50
 */
public interface RpcConstant {

    String RPC_API_PREFIX = "/rpc-api";

    String SYSTEM_NAME = "system-server";

    String SYSTEM_API_PREFIX = RPC_API_PREFIX + "/system";

    /**
     * biz 服务名
     *
     * <p>注意，需要保证和 spring.application.name 保持一致
     */
    String BIZ_NAME = "biz-server";

    /** biz 服务的前缀 */
    String BIZ_API_PREFIX = RPC_API_PREFIX + "/biz";

    /** 多租户的请求 Header */
    String HEADER_TENANT_ID = "tenant-id";
}
