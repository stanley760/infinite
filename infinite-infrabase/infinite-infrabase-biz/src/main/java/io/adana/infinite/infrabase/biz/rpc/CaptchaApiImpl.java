package io.adana.infinite.infrabase.biz.rpc;

import static io.adana.infinite.framework.common.exception.BaseResponse.success;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.infrabase.captcha.CaptchaCommonApi;
import io.adana.infinite.framework.common.infrabase.captcha.dto.CaptchaGenerateReqDTO;
import io.adana.infinite.framework.common.infrabase.captcha.dto.CaptchaRespDTO;
import io.adana.infinite.framework.common.infrabase.captcha.dto.CaptchaVerifyReqDTO;
import io.adana.infinite.framework.common.infrabase.captcha.enums.CaptchaTypeEnum;
import io.adana.infinite.infrabase.biz.domain.service.captcha.CaptchaProvider;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.LoadbalanceRules;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * 验证码 Dubbo RPC 实现
 *
 * <p>通过 {@code CaptchaProvider} 抽象支持多实现切换（滑块/点选/阿里云/腾讯云），由配置决定激活哪个。
 *
 * @author stanley
 */
@Slf4j
@DubboService(
        version = RpcConstant.INFRABASE_VERSION,
        group = RpcConstant.INFRABASE_GROUP,
        timeout = 3000,
        retries = 0,
        executes = 80, // 最大并发 80（Redis 操作，响应快，允许高并发）
        loadbalance = LoadbalanceRules.ROUND_ROBIN)
@RequiredArgsConstructor
public class CaptchaApiImpl implements CaptchaCommonApi {

    private final List<CaptchaProvider> providers;
    private Map<CaptchaTypeEnum, CaptchaProvider> providerMap;

    /** Spring 注入完成后建立 type → provider 映射 */
    @jakarta.annotation.PostConstruct
    void init() {
        providerMap =
                providers.stream()
                        .collect(
                                Collectors.toMap(
                                        CaptchaProvider::supportType, Function.identity()));
    }

    @Override
    public BaseResponse<CaptchaRespDTO> generateCaptcha(@Valid CaptchaGenerateReqDTO reqDTO) {
        CaptchaTypeEnum type = CaptchaTypeEnum.valueOf(reqDTO.getType());
        CaptchaProvider provider = providerMap.get(type);
        if (provider == null) {
            return BaseResponse.error(400, "不支持的验证码类型: " + type);
        }
        return success(provider.generate(reqDTO.getScene()));
    }

    @Override
    public BaseResponse<Boolean> verifyCaptcha(@Valid CaptchaVerifyReqDTO reqDTO) {
        // 遍历所有 provider 尝试校验（因为不知道生成时用的哪种类型，key 前缀可区分）
        // 优化：可在 reqDTO 中带上 type，这里简化为遍历
        for (CaptchaProvider provider : providers) {
            if (provider.verify(
                    reqDTO.getScene(), reqDTO.getCaptchaKey(), reqDTO.getCaptchaVerification())) {
                return success(true);
            }
        }
        return success(false);
    }
}
