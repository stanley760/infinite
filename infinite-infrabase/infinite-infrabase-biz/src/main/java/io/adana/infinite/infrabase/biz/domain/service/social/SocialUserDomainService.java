package io.adana.infinite.infrabase.biz.domain.service.social;

import io.adana.infinite.framework.common.infrabase.social.dto.SocialUserRespDTO;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.SocialUser;
import io.adana.infinite.infrabase.biz.domain.model.entity.SocialUserBind;
import io.adana.infinite.infrabase.biz.domain.repository.SocialUserBindRepository;
import io.adana.infinite.infrabase.biz.domain.repository.SocialUserRepository;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.zhyd.oauth.model.AuthCallback;
import me.zhyd.oauth.model.AuthResponse;
import me.zhyd.oauth.model.AuthToken;
import me.zhyd.oauth.model.AuthUser;
import me.zhyd.oauth.request.AuthRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 社交用户领域服务
 *
 * <p>核心职责：基于 JustAuth 引擎完成 OAuth2 授权（授权链接下发 → code 换 token → 用户信息标准化）， 持久化到 {@code SocialUser}
 * 聚合，管理与本地用户的绑定关系。
 *
 * <p>state 防 CSRF：授权链接生成时写入 Redis（{@link RedisAuthStateCache}，TTL 10min）， 回调时由 JustAuth {@code
 * AuthChecker} 校验并一次性消费。
 *
 * @author stanley
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SocialUserDomainService {

    private final SocialUserRepository socialUserRepository;
    private final SocialUserBindRepository socialUserBindRepository;
    private final JustAuthRequestFactory justAuthRequestFactory;

    /**
     * 生成第三方平台授权链接（含 state）
     *
     * <p>state 由 JustAuth 生成并缓存到 Redis，前端跳转授权页 → 平台回调携带 code + state。
     */
    public String getSocialAuthorizeUrl(Integer socialType) {
        AuthRequest authRequest = justAuthRequestFactory.getAuthRequest(socialType);
        return authRequest.authorize(null);
    }

    /**
     * 绑定社交用户（登录时可选绑定 / 登录后显式绑定）
     *
     * <p>1. code 换取社交用户信息 2. 解绑社交用户的其他绑定 3. 解绑本地用户的同类型绑定 4. 建立新绑定（冲突时自动换绑）
     *
     * @return 社交用户 openid
     */
    @Transactional(rollbackFor = Exception.class)
    public String bindSocialUser(
            Long userId, Integer userType, Integer socialType, String code, String state) {
        // 1. 获取/创建社交用户
        SocialUser socialUser = authSocialUser(socialType, userType, code, state);

        // 2. 社交用户可能之前绑定过别的本地用户，解绑
        socialUserBindRepository.deleteByUserTypeAndSocialUserId(
                userType, socialUser.getSocialUserId().getValue());

        // 3. 本地用户可能之前已绑定过该社交类型，解绑
        socialUserBindRepository.deleteByUserTypeAndUserIdAndSocialType(
                userType, userId, socialType);

        // 4. 建立新绑定
        SocialUserBind bind =
                new SocialUserBind(
                        userId, userType, socialUser.getSocialUserId().getValue(), socialType);
        socialUserBindRepository.save(bind);

        log.info(
                "[bindSocialUser] userId={}, userType={}, socialType={}, openid={}",
                userId,
                userType,
                socialType,
                socialUser.getOpenid());
        return socialUser.getOpenid();
    }

    /**
     * 通过授权码获取社交用户（社交登录入口）
     *
     * <p>code 换取第三方用户 → 查本地绑定关系。
     *
     * @return 社交用户信息（未绑定时 userId 为 null）
     */
    @Transactional(rollbackFor = Exception.class)
    public SocialUserRespDTO getSocialUserByCode(
            Integer userType, Integer socialType, String code, String state) {
        SocialUser socialUser = authSocialUser(socialType, userType, code, state);

        SocialUserBind bind =
                socialUserBindRepository
                        .findByUserTypeAndSocialUserId(
                                userType, socialUser.getSocialUserId().getValue())
                        .orElse(null);

        return SocialUserRespDTO.builder()
                .socialType(socialType)
                .openid(socialUser.getOpenid())
                .nickname(socialUser.getNickname())
                .avatar(socialUser.getAvatar())
                .userId(bind != null ? bind.getUserId() : null)
                .build();
    }

    /** 基于 userId 获取绑定的社交用户 */
    public SocialUserRespDTO getSocialUserByUserId(
            Integer userType, Long userId, Integer socialType) {
        SocialUserBind bind =
                socialUserBindRepository
                        .findByUserIdAndUserTypeAndSocialType(userId, userType, socialType)
                        .orElse(null);
        if (bind == null) {
            return null;
        }
        SocialUser socialUser =
                socialUserRepository.findByIdValue(bind.getSocialUserId()).orElse(null);
        if (socialUser == null) {
            return null;
        }
        return SocialUserRespDTO.builder()
                .socialType(socialType)
                .openid(socialUser.getOpenid())
                .nickname(socialUser.getNickname())
                .avatar(socialUser.getAvatar())
                .userId(bind.getUserId())
                .build();
    }

    /** 查询用户在各平台已绑定的社交账号列表（个人中心绑定状态展示） */
    public List<SocialUserRespDTO> listSocialBindings(Integer userType, Long userId) {
        return socialUserBindRepository.findAllByUserIdAndUserType(userId, userType).stream()
                .map(
                        bind ->
                                socialUserRepository
                                        .findByIdValue(bind.getSocialUserId())
                                        .map(
                                                socialUser ->
                                                        SocialUserRespDTO.builder()
                                                                .socialType(bind.getSocialType())
                                                                .openid(socialUser.getOpenid())
                                                                .nickname(socialUser.getNickname())
                                                                .avatar(socialUser.getAvatar())
                                                                .userId(bind.getUserId())
                                                                .build())
                                        .orElse(null))
                .filter(Objects::nonNull)
                .toList();
    }

    /** 取消绑定 */
    @Transactional(rollbackFor = Exception.class)
    public void unbindSocialUser(Long userId, Integer userType, Integer socialType, String openid) {
        socialUserRepository
                .findByTypeAndOpenid(socialType, openid)
                .ifPresent(
                        socialUser ->
                                socialUserBindRepository.deleteByUserTypeAndUserIdAndSocialType(
                                        userType, userId, socialUser.getType()));
    }

    // ===== 私有方法 =====

    /**
     * 授权获取社交用户（code → 第三方平台换 token → 获取用户信息 → 持久化）
     *
     * <p>code 有且可使用一次：DB 中已有 (type, code, state) 记录时直接复用（yudao 同源逻辑）， 否则请求第三方平台换取。
     */
    private SocialUser authSocialUser(
            Integer socialType, Integer userType, String code, String state) {
        // 1. 优先从 DB 获取（code 可二次使用）
        SocialUser existing =
                socialUserRepository
                        .findByTypeAndCodeAndState(socialType, code, state)
                        .orElse(null);
        if (existing != null) {
            return existing;
        }

        // 2. 请求第三方平台换取用户信息（JustAuth 完整流程，含 state 校验）
        OAuth2UserInfo userInfo = fetchUserInfoFromProvider(socialType, code, state);

        // 3. 持久化社交用户
        SocialUser socialUser =
                socialUserRepository
                        .findByTypeAndOpenid(socialType, userInfo.getOpenid())
                        .orElseGet(() -> SocialUser.create(socialType, userInfo.getOpenid()));
        socialUser.updateAuthInfo(
                code,
                state,
                userInfo.getAccessToken(),
                userInfo.getRawTokenInfo(),
                userInfo.getNickname(),
                userInfo.getAvatar(),
                userInfo.getRawUserInfo());
        socialUserRepository.save(socialUser);

        return socialUser;
    }

    /**
     * JustAuth 完整 OAuth2 流程（server-to-server）
     *
     * <p>state 校验（Redis 一次性消费）→ code 换 access_token → 获取用户信息 → 标准化为 {@link AuthUser}（各平台字段差异由
     * JustAuth 各平台 Request 抹平）。
     */
    private OAuth2UserInfo fetchUserInfoFromProvider(
            Integer socialType, String code, String state) {
        AuthRequest authRequest = justAuthRequestFactory.getAuthRequest(socialType);
        AuthResponse<AuthUser> response =
                authRequest.login(AuthCallback.builder().code(code).state(state).build());
        if (!response.ok() || response.getData() == null) {
            log.error(
                    "[fetchUserInfoFromProvider] JustAuth 授权失败, socialType={}, code={}, msg={}",
                    socialType,
                    response.getCode(),
                    response.getMsg());
            throw new IllegalStateException("第三方平台授权失败: " + response.getMsg());
        }

        AuthUser authUser = response.getData();
        AuthToken token = authUser.getToken();
        return OAuth2UserInfo.builder()
                .openid(authUser.getUuid())
                .nickname(
                        StringUtils.hasText(authUser.getNickname())
                                ? authUser.getNickname()
                                : authUser.getUsername())
                .avatar(authUser.getAvatar())
                .accessToken(token != null ? token.getAccessToken() : null)
                .rawTokenInfo(String.valueOf(token))
                .rawUserInfo(String.valueOf(authUser.getRawUserInfo()))
                .build();
    }
}
