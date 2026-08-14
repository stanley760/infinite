package io.adana.infinite.infrabase.biz.rpc;

import io.adana.infinite.framework.common.biz.logger.ApiErrorLogCommonApi;
import io.adana.infinite.framework.common.biz.logger.dto.ApiErrorLogCreateReqDTO;
import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.utils.bean.BeanCopyConverUtil;
import io.adana.infinite.infrabase.biz.application.command.logger.error.ApiErrorLogCommandHandler;
import io.adana.infinite.infrabase.biz.application.command.logger.error.ApiErrorLogCreateCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.LoadbalanceRules;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-08-11 15:36
 */
@Slf4j
@RequiredArgsConstructor
@DubboService(
        version = RpcConstant.INFRABASE_VERSION,
        group = RpcConstant.INFRABASE_GROUP,
        timeout = 5000,
        retries = 2,
        loadbalance = LoadbalanceRules.ROUND_ROBIN)
public class ApiErrorLogApiImpl implements ApiErrorLogCommonApi {

    private final ApiErrorLogCommandHandler commandHandler;

    @Override
    public BaseResponse<Boolean> createApiErrorLog(ApiErrorLogCreateReqDTO createDTO) {
        ApiErrorLogCreateCommand command =
                BeanCopyConverUtil.convertTo(createDTO, ApiErrorLogCreateCommand::new);

        Long id = commandHandler.handleCreate(command);
        return BaseResponse.of(id != null, "写入错误日志失败");
    }
}
