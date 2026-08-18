package io.adana.infinite.system.rpc.tenant;

import static io.adana.infinite.framework.common.exception.BaseResponse.success;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.tenant.TenantCommonApi;
import io.adana.infinite.framework.web.annotation.TenantIgnore;
import io.adana.infinite.system.application.command.tenant.query.TenantQueryHandler;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.LoadbalanceRules;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * @author stanley
 */
@Slf4j
@DubboService(
        version = RpcConstant.SYSTEM_VERSION,
        group = RpcConstant.SYSTEM_GROUP,
        timeout = 5000,
        retries = 2,
        loadbalance = LoadbalanceRules.ROUND_ROBIN)
@RequiredArgsConstructor
public class TenantRpcServiceImpl implements TenantCommonApi {

    private final TenantQueryHandler queryHandler;

    @Override
    @TenantIgnore
    public BaseResponse<List<Long>> getTenantIdList() {
        return success(queryHandler.getTenantIdList());
    }

    @Override
    @TenantIgnore
    public BaseResponse<Boolean> validTenant(Long id) {
        queryHandler.validTenant(id);
        return success(true);
    }
}
