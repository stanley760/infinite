package io.adana.infinite.infrabase.biz.rpc;

import io.adana.infinite.framework.common.biz.logger.ApiAccessLogCommonApi;
import io.adana.infinite.framework.common.biz.logger.dto.ApiAccessLogCreateReqDTO;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.infrabase.api.domain.constant.CommonConstant;
import io.adana.infinite.infrabase.biz.application.command.logger.ApiAccessLogCommandHandler;
import io.adana.infinite.infrabase.biz.application.command.logger.ApiAccessLogCreateCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.LoadbalanceRules;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * API 访问日志 RPC 实现
 *
 * <p>调用链路：DTO → Command → CommandHandler → 值对象 → 聚合根 → Repository
 *
 * @author stanley
 */
@Slf4j
@RequiredArgsConstructor
@DubboService(
        version = CommonConstant.SERVICE_VERSION,
        group = CommonConstant.SERVICE_GROUP,
        timeout = 5000,
        retries = 2,
        loadbalance = LoadbalanceRules.ROUND_ROBIN)
public class ApiAccessLogApiImpl implements ApiAccessLogCommonApi {

    private final ApiAccessLogCommandHandler commandHandler;

    @Override
    public BaseResponse<Boolean> createApiAccessLog(ApiAccessLogCreateReqDTO createDTO) {
        // DTO → Command（应用层入参对象，字段一一对应）
        ApiAccessLogCreateCommand command = new ApiAccessLogCreateCommand();
        command.setTraceId(createDTO.getTraceId());
        command.setUserId(createDTO.getUserId());
        command.setUserType(createDTO.getUserType());
        command.setApplicationName(createDTO.getApplicationName());
        command.setRequestMethod(createDTO.getRequestMethod());
        command.setRequestUrl(createDTO.getRequestUrl());
        command.setRequestParams(createDTO.getRequestParams());
        command.setResponseBody(createDTO.getResponseBody());
        command.setUserIp(createDTO.getUserIp());
        command.setUserAgent(createDTO.getUserAgent());
        command.setOperateModule(createDTO.getOperateModule());
        command.setOperateName(createDTO.getOperateName());
        command.setOperateType(createDTO.getOperateType());
        command.setBeginTime(createDTO.getBeginTime());
        command.setEndTime(createDTO.getEndTime());
        command.setDuration(createDTO.getDuration());
        command.setResultCode(createDTO.getResultCode());
        command.setResultMsg(createDTO.getResultMsg());

        // Command → Handler（内部完成 Command → 值对象 → 聚合根的转换）
        Long logId = commandHandler.handleCreate(command);

        log.info("[createApiAccessLog][创建日志成功，logId={}]", logId);
        return BaseResponse.success(true);
    }
}
