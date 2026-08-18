package io.adana.infinite.system.interfaces.admin.captcha;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.infrabase.captcha.CaptchaCommonApi;
import io.adana.infinite.framework.common.infrabase.captcha.dto.CaptchaGenerateReqDTO;
import io.adana.infinite.framework.common.infrabase.captcha.dto.CaptchaRespDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.PermitAll;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 验证码控制器
 *
 * <p>前端通过此接口获取验证码图片，校验由 AuthCommandHandler 在登录/注册时自动调用 infrabase 完成。
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/system/captcha")
@RequiredArgsConstructor
@Tag(name = "验证码", description = "验证码生成")
public class CaptchaController {

    @DubboReference(
            version = "${dubbo.reference.infrabase.version:1.0.0}",
            group = "${dubbo.reference.infrabase.group:infinite_infrabase_group}",
            check = false,
            timeout = 3000,
            retries = 0)
    private CaptchaCommonApi captchaCommonApi;

    @GetMapping("/get")
    @PermitAll
    @Operation(summary = "生成验证码")
    public BaseResponse<CaptchaRespDTO> getCaptcha(
            @RequestParam(value = "scene", defaultValue = "login") String scene,
            @RequestParam(value = "type", defaultValue = "SLIDER") String type) {
        CaptchaGenerateReqDTO reqDTO = new CaptchaGenerateReqDTO();
        reqDTO.setScene(scene);
        reqDTO.setType(type);
        return captchaCommonApi.generateCaptcha(reqDTO);
    }
}
