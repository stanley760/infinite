package io.adana.infinite.system.rpc.logger;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.logger.OperateLogCommonApi;
import io.adana.infinite.framework.common.system.logger.dto.OperateLogCreateReqDTO;
import io.adana.infinite.framework.common.utils.bean.BeanCopyConverUtil;
import io.adana.infinite.system.application.command.logger.OperateLogCommandHandler;
import io.adana.infinite.system.application.command.logger.OperateLogCreateCommand;
import io.adana.infinite.system.constant.UserConstant;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.LoadbalanceRules;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * operation record logging.
 *
 * @author stanley
 * @version 1.0
 * @date 2026-07-29 17:55
 */
@Slf4j
@RequiredArgsConstructor
@DubboService(
        version = UserConstant.SERVICE_VERSION,
        group = UserConstant.SERVICE_GROUP,
        timeout = 5000,
        retries = 2,
        loadbalance = LoadbalanceRules.ROUND_ROBIN)
public class OperateLogRpcServiceImpl implements OperateLogCommonApi {

    private final OperateLogCommandHandler commandHandler;

    @Override
    public BaseResponse<Long> createOperateLog(@Valid OperateLogCreateReqDTO dto) {
        OperateLogCreateCommand command = BeanCopyConverUtil.convertTo(dto, OperateLogCreateCommand::new);
        // todo creatorId 和 creatorName
        Long id = commandHandler.handleCreate(command);
        return BaseResponse.success(id);
    }
}
