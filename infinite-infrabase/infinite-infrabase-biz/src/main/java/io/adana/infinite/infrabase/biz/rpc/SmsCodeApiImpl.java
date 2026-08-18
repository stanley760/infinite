package io.adana.infinite.infrabase.biz.rpc;

import static io.adana.infinite.framework.common.exception.BaseResponse.success;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.infrabase.sms.SmsCodeCommonApi;
import io.adana.infinite.framework.common.infrabase.sms.dto.SmsCodeSendReqDTO;
import io.adana.infinite.framework.common.infrabase.sms.dto.SmsCodeUseReqDTO;
import io.adana.infinite.infrabase.biz.domain.service.sms.SmsCodeDomainService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.LoadbalanceRules;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * 短信验证码 Dubbo RPC 实现
 *
 * @author stanley
 */
@Slf4j
@DubboService(
        version = RpcConstant.INFRABASE_VERSION,
        group = RpcConstant.INFRABASE_GROUP,
        timeout = 3000,
        retries = 0,
        executes = 20, // 最大并发 20（SMS 网关外部调用，慢，限制并发防线程池耗尽）
        loadbalance = LoadbalanceRules.ROUND_ROBIN)
@RequiredArgsConstructor
public class SmsCodeApiImpl implements SmsCodeCommonApi {

    private final SmsCodeDomainService smsCodeDomainService;

    @Override
    public BaseResponse<Boolean> sendSmsCode(@Valid SmsCodeSendReqDTO reqDTO) {
        log.info(
                "[sendSmsCode] mobile={}, scene={}, ip={}",
                reqDTO.getMobile(),
                reqDTO.getScene(),
                reqDTO.getClientIp());
        try {
            smsCodeDomainService.sendSmsCode(
                    reqDTO.getMobile(), reqDTO.getScene(), reqDTO.getClientIp());
            return success(true);
        } catch (IllegalStateException e) {
            return BaseResponse.error(4001, e.getMessage());
        }
    }

    @Override
    public BaseResponse<Boolean> useSmsCode(@Valid SmsCodeUseReqDTO reqDTO) {
        boolean ok =
                smsCodeDomainService.useSmsCode(
                        reqDTO.getMobile(), reqDTO.getScene(), reqDTO.getCode());
        if (!ok) {
            return BaseResponse.error(4010, "短信验证码错误或已过期");
        }
        return success(true);
    }
}
