package io.adana.infinite.system.rpc.cache;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.cache.CacheAdminCommonApi;
import io.adana.infinite.framework.common.system.cache.dto.CacheHeartbeatDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheInstanceRegisterDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheStatReportDTO;
import io.adana.infinite.system.application.command.cache.CacheStatReportHandler;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * 缓存管理数据上报 RPC 实现。
 *
 * @author stanley
 */
@Slf4j
@RequiredArgsConstructor
@DubboService(version = RpcConstant.SYSTEM_VERSION, group = RpcConstant.SYSTEM_GROUP)
public class CacheAdminRpcServiceImpl implements CacheAdminCommonApi {

    private final CacheStatReportHandler reportHandler;
    private final io.adana.infinite.system.application.command.cache.CacheConfigCommandHandler
            configCommandHandler;
    private final io.adana.infinite.system.application.command.cache.CacheGovernanceCommandHandler
            governanceCommandHandler;

    @Override
    public BaseResponse<Boolean> reportStat(@Valid CacheStatReportDTO dto) {
        return BaseResponse.success(reportHandler.handleReport(dto));
    }

    @Override
    public BaseResponse<Boolean> registerInstances(@Valid CacheInstanceRegisterDTO dto) {
        return BaseResponse.success(reportHandler.handleRegister(dto));
    }

    @Override
    public BaseResponse<Boolean> heartbeat(@Valid CacheHeartbeatDTO dto) {
        return BaseResponse.success(reportHandler.handleHeartbeat(dto));
    }

    @Override
    public BaseResponse<io.adana.infinite.framework.common.system.cache.dto.CacheOverrideListDTO>
            fetchOverrides(String appName) {
        io.adana.infinite.framework.common.system.cache.dto.CacheOverrideListDTO dto =
                new io.adana.infinite.framework.common.system.cache.dto.CacheOverrideListDTO();
        dto.setAppName(appName);
        dto.setOverrides(configCommandHandler.listOverrides(appName));
        return BaseResponse.success(dto);
    }

    @Override
    public BaseResponse<Boolean> registerNamespaces(
            @Valid
                    io.adana.infinite.framework.common.system.cache.dto.CacheNamespaceRegisterDTO
                            dto) {
        return BaseResponse.success(governanceCommandHandler.handleRegister(dto));
    }

    @Override
    public BaseResponse<io.adana.infinite.framework.common.system.cache.dto.CachePolicyListDTO>
            fetchPolicies(String appName) {
        io.adana.infinite.framework.common.system.cache.dto.CachePolicyListDTO dto =
                new io.adana.infinite.framework.common.system.cache.dto.CachePolicyListDTO();
        dto.setAppName(appName);
        dto.setMode(governanceCommandHandler.getMode(appName));
        dto.setPolicies(governanceCommandHandler.listPolicies(appName));
        return BaseResponse.success(dto);
    }
}
