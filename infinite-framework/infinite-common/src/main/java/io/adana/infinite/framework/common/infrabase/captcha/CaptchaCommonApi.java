package io.adana.infinite.framework.common.infrabase.captcha;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.infrabase.captcha.dto.CaptchaGenerateReqDTO;
import io.adana.infinite.framework.common.infrabase.captcha.dto.CaptchaRespDTO;
import io.adana.infinite.framework.common.infrabase.captcha.dto.CaptchaVerifyReqDTO;
import jakarta.validation.Valid;

/**
 * 验证码跨服务 RPC 接口
 *
 * <p>由 {@code infinite-infrabase-biz} 提供 Dubbo 实现。调用方（如 system）通过 {@code @DubboReference} 注入。
 *
 * <p>抽象层设计：当前基于 Redisson 自研滑块/点选验证码，未来可无缝切换为阿里云/腾讯云验证码 SaaS —— 只需在 infrabase 中替换实现类，调用方零改动。
 *
 * @author stanley
 */
public interface CaptchaCommonApi {

    /**
     * 生成验证码
     *
     * @param reqDTO 验证码生成请求（场景 + 类型）
     * @return 验证码响应（key + 背景图 + 滑块图 / Base64）
     */
    BaseResponse<CaptchaRespDTO> generateCaptcha(@Valid CaptchaGenerateReqDTO reqDTO);

    /**
     * 校验验证码（一次性消费，Lua 原子操作）
     *
     * @param reqDTO 验证码校验请求（key + 答案）
     * @return success=校验通过；fail=验证码错误/过期
     */
    BaseResponse<Boolean> verifyCaptcha(@Valid CaptchaVerifyReqDTO reqDTO);
}
