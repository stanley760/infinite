package io.adana.infinite.security.config.security;

import com.mzt.logapi.service.ILogRecordService;
import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.system.logger.OperateLogCommonApi;
import io.adana.infinite.framework.common.system.oauth2.OAuth2TokenCommonApi;
import io.adana.infinite.framework.common.system.permission.PermissionCommonApi;
import io.adana.infinite.security.service.operatelog.OperateLogRecordServiceImpl;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * 安全模块的 RPC 消费者自动装配
 *
 * @author stanley
 */
@AutoConfiguration
public class InfiniteSecurityRpcAutoConfiguration {

    @DubboReference(
            version = RpcConstant.SYSTEM_VERSION,
            group = RpcConstant.SYSTEM_GROUP,
            timeout = 5000,
            retries = 2,
            check = false)
    private OAuth2TokenCommonApi oauth2TokenApi;

    @DubboReference(
            version = RpcConstant.SYSTEM_VERSION,
            group = RpcConstant.SYSTEM_GROUP,
            timeout = 5000,
            retries = 2,
            check = false)
    private PermissionCommonApi permissionApi;

    @DubboReference(
            version = RpcConstant.SYSTEM_VERSION,
            group = RpcConstant.SYSTEM_GROUP,
            timeout = 5000,
            retries = 2,
            check = false)
    private OperateLogCommonApi operateLogCommonApi;

    @Bean
    public OAuth2TokenCommonApi oauth2TokenCommonApi() {
        return oauth2TokenApi;
    }

    @Bean
    public PermissionCommonApi permissionCommonApi() {
        return permissionApi;
    }

    @Bean
    public OperateLogCommonApi operateLogCommonApi() {
        return operateLogCommonApi;
    }

    @Bean
    @Primary
    public ILogRecordService iLogRecordService() {
        return new OperateLogRecordServiceImpl();
    }
}
