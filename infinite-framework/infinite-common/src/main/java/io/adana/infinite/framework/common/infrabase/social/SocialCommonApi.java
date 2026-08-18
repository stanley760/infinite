package io.adana.infinite.framework.common.infrabase.social;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.infrabase.social.dto.SocialUserBindReqDTO;
import io.adana.infinite.framework.common.infrabase.social.dto.SocialUserRespDTO;
import jakarta.validation.Valid;

/**
 * 社交用户跨服务 RPC 接口
 *
 * <p>由 {@code infinite-infrabase-biz} 提供 Dubbo 实现。调用方（如 system）通过 {@code @DubboReference} 注入。
 *
 * <p>当前基于 Spring Security OAuth2 Client + weixin-java 实现，未来可切换为 Authing 等 SaaS IdP。
 *
 * @author stanley
 */
public interface SocialCommonApi {

    /**
     * 绑定社交用户（登录时可选绑定）
     *
     * @param reqDTO 绑定请求（userId + userType + socialType + code + state）
     * @return 社交用户 openid
     */
    BaseResponse<String> bindSocialUser(@Valid SocialUserBindReqDTO reqDTO);

    /**
     * 取消绑定社交用户
     *
     * @param userId 用户编号
     * @param userType 用户类型
     * @param socialType 社交平台类型
     * @param openid 社交 openid
     * @return success=解绑成功
     */
    BaseResponse<Boolean> unbindSocialUser(
            Long userId, Integer userType, Integer socialType, String openid);

    /**
     * 通过授权码获取社交用户（社交登录入口）
     *
     * <p>用 code 换取第三方平台用户信息，再查本地绑定关系。
     *
     * @param userType 用户类型
     * @param socialType 社交平台类型
     * @param code 授权码
     * @param state state（CSRF 防护）
     * @return 社交用户信息（含关联的 userId，未绑定时 userId 为 null）
     */
    BaseResponse<SocialUserRespDTO> getSocialUserByCode(
            Integer userType, Integer socialType, String code, String state);

    /**
     * 基于 userId 获取绑定的社交用户
     *
     * @param userType 用户类型
     * @param userId 用户编号
     * @param socialType 社交平台类型
     * @return 社交用户信息（未绑定时返回 null）
     */
    BaseResponse<SocialUserRespDTO> getSocialUserByUserId(
            Integer userType, Long userId, Integer socialType);
}
