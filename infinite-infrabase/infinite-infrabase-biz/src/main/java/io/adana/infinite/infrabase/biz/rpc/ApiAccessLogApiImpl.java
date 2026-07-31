package io.adana.infinite.infrabase.biz.rpc;

import io.adana.infinite.framework.common.biz.logger.ApiAccessLogCommonApi;
import io.adana.infinite.framework.common.biz.logger.dto.ApiAccessLogCreateReqDTO;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.utils.bean.BeanCopyConverUtil;
import io.adana.infinite.infrabase.api.domain.constant.CommonConstant;
import io.adana.infinite.infrabase.biz.application.command.logger.ApiAccessLogCommandHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.LoadbalanceRules;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-07-31 15:02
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
//        BeanCopyConverUtil.convertTo(createDTO,
        return null;
    }
}
