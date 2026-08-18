package io.adana.infinite.framework.common.infrabase.sms;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.infrabase.sms.dto.SmsCodeSendReqDTO;
import io.adana.infinite.framework.common.infrabase.sms.dto.SmsCodeUseReqDTO;
import jakarta.validation.Valid;

/**
 * 短信验证码跨服务 RPC 接口
 *
 * <p>由 {@code infinite-infrabase-biz} 提供 Dubbo 实现。验证码存储在 Redis，支持发送频率限制。
 *
 * <p>当前为 Redis 自研实现（开发环境生成固定验证码 1234）， 未来可切换为阿里云短信/腾讯云短信 SaaS —— 只需替换 infrabase 中的 SmsSender
 * 实现，调用方零改动。
 *
 * @author stanley
 */
public interface SmsCodeCommonApi {

    /**
     * 发送短信验证码
     *
     * @param reqDTO 发送请求（手机号 + 场景 + IP）
     * @return success=发送成功
     */
    BaseResponse<Boolean> sendSmsCode(@Valid SmsCodeSendReqDTO reqDTO);

    /**
     * 使用（校验并消费）短信验证码
     *
     * @param reqDTO 使用请求（手机号 + 场景 + 验证码 + IP）
     * @return success=校验通过；fail=验证码错误/过期
     */
    BaseResponse<Boolean> useSmsCode(@Valid SmsCodeUseReqDTO reqDTO);
}
