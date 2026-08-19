package io.adana.infinite.infrabase.biz.rpc;

import static io.adana.infinite.framework.common.exception.BaseResponse.success;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.infrabase.social.SocialCommonApi;
import io.adana.infinite.framework.common.infrabase.social.dto.SocialUserBindReqDTO;
import io.adana.infinite.framework.common.infrabase.social.dto.SocialUserRespDTO;
import io.adana.infinite.infrabase.biz.domain.service.social.SocialUserDomainService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.LoadbalanceRules;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * 社交用户 Dubbo RPC 实现
 *
 * @author stanley
 */
@Slf4j
@DubboService(
        version = RpcConstant.INFRABASE_VERSION,
        group = RpcConstant.INFRABASE_GROUP,
        timeout = 5000,
        retries = 0,
        loadbalance = LoadbalanceRules.ROUND_ROBIN)
@RequiredArgsConstructor
public class SocialApiImpl implements SocialCommonApi {

    private final SocialUserDomainService socialUserDomainService;

    @Override
    public BaseResponse<String> getSocialAuthorizeUrl(Integer socialType) {
        return success(socialUserDomainService.getSocialAuthorizeUrl(socialType));
    }

    @Override
    public BaseResponse<String> bindSocialUser(@Valid SocialUserBindReqDTO reqDTO) {
        log.info(
                "[bindSocialUser] userId={}, userType={}, socialType={}",
                reqDTO.getUserId(),
                reqDTO.getUserType(),
                reqDTO.getSocialType());
        String openid =
                socialUserDomainService.bindSocialUser(
                        reqDTO.getUserId(),
                        reqDTO.getUserType(),
                        reqDTO.getSocialType(),
                        reqDTO.getCode(),
                        reqDTO.getState());
        return success(openid);
    }

    @Override
    public BaseResponse<Boolean> unbindSocialUser(
            Long userId, Integer userType, Integer socialType, String openid) {
        socialUserDomainService.unbindSocialUser(userId, userType, socialType, openid);
        return success(true);
    }

    @Override
    public BaseResponse<SocialUserRespDTO> getSocialUserByCode(
            Integer userType, Integer socialType, String code, String state) {
        SocialUserRespDTO resp =
                socialUserDomainService.getSocialUserByCode(userType, socialType, code, state);
        return success(resp);
    }

    @Override
    public BaseResponse<SocialUserRespDTO> getSocialUserByUserId(
            Integer userType, Long userId, Integer socialType) {
        SocialUserRespDTO resp =
                socialUserDomainService.getSocialUserByUserId(userType, userId, socialType);
        return success(resp);
    }

    @Override
    public BaseResponse<List<SocialUserRespDTO>> listSocialBindings(Integer userType, Long userId) {
        return success(socialUserDomainService.listSocialBindings(userType, userId));
    }
}
