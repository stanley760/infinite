package io.adana.infinite.infrabase.biz.rpc;

import static io.adana.infinite.framework.common.exception.BaseResponse.success;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.infrabase.loginrisk.LoginRiskCommonApi;
import io.adana.infinite.framework.common.infrabase.loginrisk.dto.LoginRiskCheckReqDTO;
import io.adana.infinite.framework.common.infrabase.loginrisk.dto.LoginRiskRecordReqDTO;
import io.adana.infinite.infrabase.biz.domain.service.loginrisk.LoginRiskDomainService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.LoadbalanceRules;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * 登录风控 Dubbo RPC 实现
 *
 * @author stanley
 */
@Slf4j
@DubboService(
        version = RpcConstant.INFRABASE_VERSION,
        group = RpcConstant.INFRABASE_GROUP,
        timeout = 3000,
        retries = 0,
        executes = 50, // 最大并发 50（Redis 操作，响应快）
        loadbalance = LoadbalanceRules.ROUND_ROBIN)
@RequiredArgsConstructor
public class LoginRiskApiImpl implements LoginRiskCommonApi {

    private final LoginRiskDomainService loginRiskDomainService;

    @Override
    public BaseResponse<Boolean> checkLoginRisk(@Valid LoginRiskCheckReqDTO reqDTO) {
        String reason =
                loginRiskDomainService.checkRisk(reqDTO.getUsername(), reqDTO.getClientIp());
        if (reason != null) {
            return BaseResponse.error(4001, reason);
        }
        return success(true);
    }

    @Override
    public BaseResponse<Boolean> recordLoginResult(@Valid LoginRiskRecordReqDTO reqDTO) {
        loginRiskDomainService.recordResult(
                reqDTO.getUsername(), reqDTO.getClientIp(), reqDTO.getSuccess());
        return success(true);
    }
}
