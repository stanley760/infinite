package io.adana.infinite.infrabase.biz.domain.service.social;

import io.adana.infinite.framework.common.infrabase.social.dto.SocialUserRespDTO;
import io.adana.infinite.framework.common.infrabase.social.enums.SocialTypeEnum;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.SocialUser;
import io.adana.infinite.infrabase.biz.domain.model.entity.SocialUserBind;
import io.adana.infinite.infrabase.biz.domain.repository.SocialUserBindRepository;
import io.adana.infinite.infrabase.biz.domain.repository.SocialUserRepository;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 社交用户领域服务
 *
 * <p>核心职责：用 code 换取第三方平台用户信息（JustAuth 替代方案 → Spring Security OAuth2 Client）， 持久化到 {@code
 * SocialUser} 聚合，管理与本地用户的绑定关系。
 *
 * <p>state 防 CSRF：生成时写入 Redis（TTL 10min），回调时校验并删除。
 *
 * <p>微信平台（小程序/公众号/开放平台）使用 weixin-java SDK，不走 OAuth2 Client（SDK 对微信更专业）。
 *
 * @author stanley
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SocialUserDomainService {

    private static final String STATE_KEY_PREFIX = "social:state:";
    private static final long STATE_TTL_MINUTES = 10;

    private final SocialUserRepository socialUserRepository;
    private final SocialUserBindRepository socialUserBindRepository;
    private final RedissonClient redissonClient;
    private final ClientRegistrationRepository clientRegistrationRepository;
    private final SocialOAuth2Client socialOAuth2Client;

    /**
     * 绑定社交用户（登录时可选绑定）
     *
     * <p>1. code 换取社交用户信息 2. 解绑社交用户的其他绑定 3. 解绑本地用户的同类型绑定 4. 建立新绑定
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
                .openid(socialUser.getOpenid())
                .nickname(socialUser.getNickname())
                .avatar(socialUser.getAvatar())
                .userId(bind.getUserId())
                .build();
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

        // 2. 请求第三方平台换取用户信息
        OAuth2UserInfo userInfo = fetchUserInfoFromProvider(socialType, userType, code, state);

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
     * 调用第三方平台获取用户信息
     *
     * <p>完整 OAuth2 授权码流程： code → access_token（token endpoint） → 用户信息（user-info endpoint）。 使用 {@link
     * SocialOAuth2Client}（WebClient）进行 server-to-server 调用， 不依赖 SecurityFilterChain 的浏览器重定向流程。
     *
     * <p>各平台字段差异通过 {@code ClientRegistration.userInfoEndpoint.userNameAttributeName} 抹平。
     * 微信平台（WECHAT_MP/WECHAT_MINI_PROGRAM）走 weixin-java SDK，不走 OAuth2 Client。
     */
    private OAuth2UserInfo fetchUserInfoFromProvider(
            Integer socialType, Integer userType, String code, String state) {
        SocialTypeEnum typeEnum = SocialTypeEnum.valueOfType(socialType);
        if (typeEnum == null) {
            throw new IllegalArgumentException("不支持的社交平台类型: " + socialType);
        }

        // 微信平台走 weixin-java SDK（二期预留，当前走 OAuth2 Client 通用流程）
        // if (typeEnum.name().startsWith("WECHAT")) { return fetchWechatUserInfo(...); }

        // 1. 获取 ClientRegistration 中的 redirect-uri（与前端授权时一致）
        ClientRegistration registration = socialOAuth2Client.getRegistration(socialType);
        String redirectUri = registration.getRedirectUri();

        // 2. 授权码换取 access_token（server-to-server POST → token endpoint）
        Map<String, Object> tokenResp =
                socialOAuth2Client.exchangeCodeForToken(socialType, code, redirectUri);
        String accessToken = (String) tokenResp.get("access_token");

        // 3. access_token 获取用户信息（GET → user-info endpoint）
        Map<String, Object> userInfo = socialOAuth2Client.fetchUserInfo(socialType, accessToken);

        // 4. 映射为统一的 OAuth2UserInfo（字段因平台而异，通过 userNameAttributeName 取 openid）
        String userNameAttr =
                registration.getProviderDetails().getUserInfoEndpoint().getUserNameAttributeName();
        String openid = String.valueOf(userInfo.get(userNameAttr));

        return OAuth2UserInfo.builder()
                .openid(openid)
                .nickname(getStringValue(userInfo, "nickname", "name", "login", "userName"))
                .avatar(getStringValue(userInfo, "avatar", "avatar_url", "headimgurl", "picture"))
                .accessToken(accessToken)
                .rawTokenInfo(tokenResp.toString())
                .rawUserInfo(userInfo.toString())
                .build();
    }

    /** 从 Map 中按优先级取第一个非空字符串值（各平台字段名不同） */
    private String getStringValue(Map<String, Object> map, String... keys) {
        for (String key : keys) {
            Object val = map.get(key);
            if (val != null && !val.toString().isEmpty()) {
                return val.toString();
            }
        }
        return null;
    }

    /** 生成 state 并存入 Redis（CSRF 防护） */
    public String generateState(Integer socialType) {
        String state = UUID.randomUUID().toString();
        RBucket<String> bucket =
                redissonClient.getBucket(STATE_KEY_PREFIX + socialType + ":" + state);
        bucket.set("1", STATE_TTL_MINUTES, TimeUnit.MINUTES);
        return state;
    }

    /** 校验并消费 state（一次性） */
    public boolean validateAndConsumeState(Integer socialType, String state) {
        if (!StringUtils.hasText(state)) {
            return false;
        }
        RBucket<String> bucket =
                redissonClient.getBucket(STATE_KEY_PREFIX + socialType + ":" + state);
        String val = bucket.getAndDelete();
        return val != null;
    }
}
