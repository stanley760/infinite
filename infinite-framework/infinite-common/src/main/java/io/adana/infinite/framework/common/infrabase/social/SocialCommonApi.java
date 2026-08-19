package io.adana.infinite.framework.common.infrabase.social;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.infrabase.social.dto.SocialUserBindReqDTO;
import io.adana.infinite.framework.common.infrabase.social.dto.SocialUserRespDTO;
import jakarta.validation.Valid;
import java.util.List;

/**
 * 社交用户跨服务 RPC 接口
 *
 * <p>由 {@code infinite-infrabase-biz} 提供 Dubbo 实现。调用方（如 system）通过 {@code @DubboReference} 注入。
 *
 * <p>基于 JustAuth 引擎实现，未来可切换为 Authing 等 SaaS IdP。
 *
 * @author stanley
 */
public interface SocialCommonApi {

    /**
     * 生成第三方平台授权链接（含 state，写入 Redis 一次性消费）
     *
     * @param socialType 社交平台类型
     * @return 授权跳转 URL
     */
    BaseResponse<String> getSocialAuthorizeUrl(Integer socialType);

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

    /**
     * 查询用户在各平台已绑定的社交账号列表
     *
     * @param userType 用户类型
     * @param userId 用户编号
     * @return 绑定的社交账号列表（含平台类型/openid/昵称/头像，未绑定任何平台时为空列表）
     */
    BaseResponse<List<SocialUserRespDTO>> listSocialBindings(Integer userType, Long userId);
}
