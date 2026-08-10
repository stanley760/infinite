package io.adana.infinite.framework.common.domain.consts;

/**
 * @author stanley
 * @version v1.0
 * @date 2026/02/26 11:50
 */
public interface RpcConstant {

    String RPC_API_PREFIX = "/rpc-api";

    String SYSTEM_NAME = "infinite-system";

    String SYSTEM_API_PREFIX = RPC_API_PREFIX + "/system";

    /** biz 服务的前缀 */
    String BIZ_API_PREFIX = RPC_API_PREFIX + "/biz";

    /** 多租户的请求 Header */
    String HEADER_TENANT_ID = "tenant-id";

    String INFRABASE_VERSION = "1.0.0";

    String INFRABASE_GROUP = "infinite_infrabase_group";

    String SYSTEM_VERSION = "1.0.0";

    String SYSTEM_GROUP = "infinite_system_group";
}
