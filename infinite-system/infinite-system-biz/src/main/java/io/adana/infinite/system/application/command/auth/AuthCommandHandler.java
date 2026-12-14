package io.adana.infinite.system.application.command.auth;

import io.adana.infinite.framework.common.context.TenantContextHolder;
import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.domain.enums.UserTypeEnum;
import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.infrabase.captcha.CaptchaCommonApi;
import io.adana.infinite.framework.common.infrabase.captcha.dto.CaptchaVerifyReqDTO;
import io.adana.infinite.framework.common.infrabase.loginrisk.LoginRiskCommonApi;
import io.adana.infinite.framework.common.infrabase.loginrisk.dto.LoginRiskCheckReqDTO;
import io.adana.infinite.framework.common.infrabase.loginrisk.dto.LoginRiskRecordReqDTO;
import io.adana.infinite.framework.common.infrabase.sms.enums.SmsSceneEnum;
import io.adana.infinite.framework.common.infrabase.social.SocialCommonApi;
import io.adana.infinite.framework.common.infrabase.social.dto.SocialUserBindReqDTO;
import io.adana.infinite.framework.common.infrabase.social.dto.SocialUserRespDTO;
import io.adana.infinite.infrabase.api.loginlog.LoginLogTypeEnum;
import io.adana.infinite.system.domain.exception.AuthException;
import io.adana.infinite.system.domain.model.aggregate.OAuth2AccessToken;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.domain.service.OAuth2TokenDomainService;
import io.adana.infinite.system.domain.service.PasswordEncryptionService;
import io.adana.infinite.system.domain.service.UserDomainService;
import io.adana.infinite.system.dto.enums.UserStatusEnum;
import io.adana.infinite.system.interfaces.admin.auth.vo.AuthLoginReqVO;
import io.adana.infinite.system.interfaces.admin.auth.vo.AuthRegisterReqVO;
import io.adana.infinite.system.interfaces.admin.auth.vo.AuthSendSmsReqVO;
import io.adana.infinite.system.interfaces.admin.auth.vo.AuthSmsLoginReqVO;
import io.adana.infinite.system.interfaces.admin.auth.vo.AuthSocialBindListRespVO;
import io.adana.infinite.system.interfaces.admin.auth.vo.AuthSocialLoginReqVO;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * CQRS 命令端 — 认证写操作
 *
 * <p>登录方式：账号密码（验证码 + 可选社交绑定）/ 社交登录 / 短信登录 / 注册。 注销：移除访问令牌（级联刷新令牌）。 刷新：复用刷新令牌签发新访问令牌。
 *
 * <p>验证码 / 社交 / 风控均通过 Dubbo RPC 调用 {@code infinite-infrabase-biz}， 实现与业务解耦，未来可无缝切换 SaaS。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthCommandHandler {

    private static final String DEFAULT_CLIENT_ID = "default";
    private static final String CAPTCHA_SCENE_LOGIN = "login";
    private static final String CAPTCHA_SCENE_REGISTER = "register";
    private static final String CAPTCHA_SCENE_SMS = "sms";

    private final UserRepository userRepository;
    private final PasswordEncryptionService passwordEncryptionService;
    private final OAuth2TokenDomainService oAuth2TokenDomainService;
    private final UserDomainService userDomainService;
    private final io.adana.infinite.system.application.command.loginlog.LoginLogCommandHandler
            loginLogCommandHandler;

    private final io.adana.infinite.system.application.command.tenant.query.TenantQueryHandler
            tenantQueryHandler;

    @DubboReference(
            version = RpcConstant.INFRABASE_VERSION,
            group = RpcConstant.INFRABASE_GROUP,
            check = false)
    private CaptchaCommonApi captchaCommonApi;

    @DubboReference(
            version = RpcConstant.INFRABASE_VERSION,
            group = RpcConstant.INFRABASE_GROUP,
            check = false)
    private SocialCommonApi socialCommonApi;

    @DubboReference(
            version = RpcConstant.INFRABASE_VERSION,
            group = RpcConstant.INFRABASE_GROUP,
            check = false)
    private LoginRiskCommonApi loginRiskCommonApi;

    @DubboReference(
            version = RpcConstant.INFRABASE_VERSION,
            group = RpcConstant.INFRABASE_GROUP,
            check = false)
    private io.adana.infinite.framework.common.infrabase.sms.SmsCodeCommonApi smsCodeCommonApi;

    @Value("${infinite.captcha.enable:true}")
    private boolean captchaEnable;

    // ============ 账号密码登录（验证码 + 风控 + 可选社交绑定）============

    @Transactional(rollbackFor = Exception.class)
    public OAuth2AccessToken handleLogin(AuthLoginReqVO reqVO, String loginIp, String userAgent) {
        // 1. 风控前置检查（账号是否被锁定 / IP 是否被拉黑）
        checkLoginRisk(riskKey(reqVO.getUsername()), loginIp);

        // 2. 校验验证码
        verifyCaptcha(CAPTCHA_SCENE_LOGIN, reqVO.getCaptchaKey(), reqVO.getCaptchaVerification());

        // 3. 账号密码校验（按当前租户查用户，天然限定在本租户内）
        User user;
        try {
            user = authenticate(reqVO.getUsername(), reqVO.getPassword());
        } catch (ServerException e) {
            // 记录失败（风控 + 登录日志）
            recordLoginResult(riskKey(reqVO.getUsername()), loginIp, false);
            loginLogCommandHandler.recordLoginLog(
                    null,
                    UserTypeEnum.ADMIN.getValue(),
                    reqVO.getUsername(),
                    LoginLogTypeEnum.LOGIN_USERNAME,
                    false,
                    e.getMessage(),
                    loginIp,
                    userAgent);
            throw e;
        }

        // 4. 可选：绑定社交用户
        if (reqVO.getSocialType() != null) {
            bindSocialUser(
                    user.getUserId().getValue(),
                    UserTypeEnum.ADMIN.getValue(),
                    reqVO.getSocialType(),
                    reqVO.getSocialCode(),
                    reqVO.getSocialState());
        }

        // 5. 签发令牌 + 记录成功
        OAuth2AccessToken token =
                createTokenAfterLoginSuccess(
                        user, reqVO.getUsername(), loginIp, LoginLogTypeEnum.LOGIN_USERNAME);
        recordLoginResult(riskKey(reqVO.getUsername()), loginIp, true);
        return token;
    }

    // ============ 社交登录（已绑定用户走此入口）============

    @Transactional(rollbackFor = Exception.class)
    public OAuth2AccessToken handleSocialLogin(
            AuthSocialLoginReqVO reqVO, HttpServletRequest request) {
        String loginIp = request.getRemoteAddr();
        // 1. code 换取社交用户 + 查绑定关系（RPC → infrabase）
        BaseResponse<SocialUserRespDTO> resp =
                socialCommonApi.getSocialUserByCode(
                        UserTypeEnum.ADMIN.getValue(),
                        reqVO.getType(),
                        reqVO.getCode(),
                        reqVO.getState());
        if (!resp.isSuccess() || resp.getData() == null || resp.getData().getUserId() == null) {
            throw new ServerException(AuthException.AUTH_THIRD_LOGIN_NOT_BIND);
        }

        // 2. 风控前置检查（IP 黑名单 / 身份锁定，社交身份以 openid 为键）
        checkLoginRisk(riskKey("social_" + resp.getData().getOpenid()), loginIp);

        // 3. 查本地用户
        User user =
                userRepository
                        .findById(
                                new io.adana.infinite.system.domain.model.valueobject.UserId(
                                        resp.getData().getUserId()))
                        .orElseThrow(() -> new ServerException(AuthException.AUTH_USER_NOT_EXISTS));

        // 4. 签发令牌
        return createTokenAfterLoginSuccess(
                user, user.getUsername(), loginIp, LoginLogTypeEnum.LOGIN_SOCIAL);
    }

    // ============ 社交绑定管理（登录态，个人中心）============

    /**
     * 获取第三方平台授权链接（含 state，RPC → infrabase，state 写入 Redis 一次性消费）
     *
     * <p>无本地 DML，不加 @Transactional。
     */
    public String handleSocialAuthUrl(Integer socialType) {
        BaseResponse<String> resp = socialCommonApi.getSocialAuthorizeUrl(socialType);
        if (!resp.isSuccess() || resp.getData() == null) {
            throw new ServerException(resp.getMsg(), resp.getCode());
        }
        return resp.getData();
    }

    /** 登录后绑定社交账号（写操作全部在 infrabase 侧，本地无 DML，不加 @Transactional） */
    public void handleSocialBind(Long userId, Integer socialType, String code, String state) {
        bindSocialUser(userId, UserTypeEnum.ADMIN.getValue(), socialType, code, state);
    }

    /**
     * 解绑社交账号：先验证当前密码（防止 token 被盗后恶意解绑换绑），再 RPC 解绑
     *
     * <p>本地无 DML，不加 @Transactional。
     */
    public void handleSocialUnbind(Long userId, Integer socialType, String password) {
        // 1. 验证当前密码
        User user =
                userRepository
                        .findById(
                                new io.adana.infinite.system.domain.model.valueobject.UserId(
                                        userId))
                        .orElseThrow(() -> new ServerException(AuthException.AUTH_USER_NOT_EXISTS));
        Asserts.isTrue(user.getPassword().matches(password, passwordEncryptionService))
                .throwException(AuthException.AUTH_LOGIN_BAD_CREDENTIALS);

        // 2. 查已绑定的社交用户 openid
        BaseResponse<SocialUserRespDTO> resp =
                socialCommonApi.getSocialUserByUserId(
                        UserTypeEnum.ADMIN.getValue(), userId, socialType);
        if (!resp.isSuccess() || resp.getData() == null) {
            throw new ServerException(AuthException.AUTH_SOCIAL_BIND_NOT_EXISTS);
        }

        // 3. RPC 解绑
        BaseResponse<Boolean> unbindResp =
                socialCommonApi.unbindSocialUser(
                        userId,
                        UserTypeEnum.ADMIN.getValue(),
                        socialType,
                        resp.getData().getOpenid());
        if (!unbindResp.isSuccess()) {
            throw new ServerException(unbindResp.getMsg(), unbindResp.getCode());
        }
        log.info("[handleSocialUnbind] userId={}, socialType={}", userId, socialType);
    }

    /** 查询当前用户在各平台的绑定列表（无 DML，不加 @Transactional） */
    public List<AuthSocialBindListRespVO> handleSocialBindList(Long userId) {
        BaseResponse<List<SocialUserRespDTO>> resp =
                socialCommonApi.listSocialBindings(UserTypeEnum.ADMIN.getValue(), userId);
        if (!resp.isSuccess() || resp.getData() == null) {
            throw new ServerException(resp.getMsg(), resp.getCode());
        }
        return resp.getData().stream()
                .map(
                        dto -> {
                            AuthSocialBindListRespVO item = new AuthSocialBindListRespVO();
                            item.setSocialType(dto.getSocialType());
                            item.setOpenid(dto.getOpenid());
                            item.setNickname(dto.getNickname());
                            item.setAvatar(dto.getAvatar());
                            return item;
                        })
                .toList();
    }

    // ============ 短信登录 ============

    @Transactional(rollbackFor = Exception.class)
    public OAuth2AccessToken handleSmsLogin(AuthSmsLoginReqVO reqVO, HttpServletRequest request) {
        String loginIp = request.getRemoteAddr();
        // 1. 风控前置检查（账号锁定 / IP 黑名单）
        checkLoginRisk(riskKey(reqVO.getMobile()), loginIp);

        // 2. 校验短信验证码（RPC → infrabase，一次性消费）
        verifySmsCode(
                reqVO.getMobile(), reqVO.getCode(), SmsSceneEnum.ADMIN_LOGIN.getScene(), loginIp);

        // 3. 按手机号查用户
        User user =
                userRepository
                        .findByMobile(reqVO.getMobile())
                        .orElseThrow(
                                () -> new ServerException(AuthException.AUTH_MOBILE_NOT_EXISTS));

        // 4. 签发令牌
        return createTokenAfterLoginSuccess(
                user, reqVO.getMobile(), loginIp, LoginLogTypeEnum.LOGIN_MOBILE);
    }

    // ============ 注册 ============

    @Transactional(rollbackFor = Exception.class)
    public OAuth2AccessToken handleRegister(AuthRegisterReqVO reqVO, HttpServletRequest request) {
        String loginIp = request.getRemoteAddr();
        // 1. 校验验证码
        verifyCaptcha(
                CAPTCHA_SCENE_REGISTER, reqVO.getCaptchaKey(), reqVO.getCaptchaVerification());

        // 2. 注册是免登录入口：服务端强制校验租户的注册策略与账号配额（不依赖前端隐藏入口）
        tenantQueryHandler.validateRegisterAllowed();
        tenantQueryHandler.validateTenantUserQuota();

        // 3. 校验唯一性（租户内的用户名 + 手机号）+ 创建用户
        userDomainService.validateUserUnique(null, reqVO.getUsername(), reqVO.getMobile(), null);
        User user =
                userDomainService.createUser(
                        reqVO.getUsername(),
                        reqVO.getPassword(),
                        reqVO.getNickname(),
                        reqVO.getMobile());
        userRepository.save(user);

        // 4. 可选：注册即绑定社交账号（快捷登录两步流程：社交授权 → 补账号信息 → 注册即完成绑定）
        if (reqVO.getSocialType() != null) {
            bindSocialUser(
                    user.getUserId().getValue(),
                    UserTypeEnum.ADMIN.getValue(),
                    reqVO.getSocialType(),
                    reqVO.getSocialCode(),
                    reqVO.getSocialState());
        }

        // 5. 签发令牌
        log.info(
                "[handleRegister] userId={}, username={}",
                user.getUserId().getValue(),
                reqVO.getUsername());
        return createTokenAfterLoginSuccess(
                user, reqVO.getUsername(), loginIp, LoginLogTypeEnum.LOGIN_USERNAME);
    }

    // ============ 注销 / 刷新 ============

    @Transactional(rollbackFor = Exception.class)
    public void handleLogout(String accessToken) {
        OAuth2AccessToken removed = oAuth2TokenDomainService.removeAccessToken(accessToken);
        if (removed != null) {
            log.info("[handleLogout] userId={}", removed.getUserId());
        }
    }

    /**
     * 刷新访问令牌
     *
     * <p>续期前校验刷新令牌所属租户的状态：已停用 / 已到期的租户不再续期（与新访问令牌的租户一致，不取当前请求的租户头）。
     */
    @Transactional(rollbackFor = Exception.class)
    public OAuth2AccessToken handleRefreshToken(String refreshToken) {
        oAuth2TokenDomainService
                .getRefreshTokenTenantId(refreshToken)
                .ifPresent(tenantQueryHandler::validateTenant);
        return oAuth2TokenDomainService.refreshAccessToken(refreshToken, DEFAULT_CLIENT_ID);
    }

    // ============ 发送短信验证码 ============

    /**
     * 发送短信验证码（管理员登录场景）
     *
     * <p>图形验证码前置校验（scene=sms，需与前端生成验证码时的 scene 一致，防短信轰炸）； 60s/手机号频控由 infrabase 侧 Redis 限流兜底。
     */
    public void handleSendSmsCode(AuthSendSmsReqVO reqVO, String clientIp) {
        // 1. 图形验证码前置（防轰炸第一道闸）
        verifyCaptcha(CAPTCHA_SCENE_SMS, reqVO.getCaptchaKey(), reqVO.getCaptchaVerification());

        // 2. RPC 发送（场景服务端固定为管理员登录，防止滥用其他场景）
        io.adana.infinite.framework.common.infrabase.sms.dto.SmsCodeSendReqDTO reqDTO =
                new io.adana.infinite.framework.common.infrabase.sms.dto.SmsCodeSendReqDTO();
        reqDTO.setMobile(reqVO.getMobile());
        reqDTO.setScene(SmsSceneEnum.ADMIN_LOGIN.getScene());
        reqDTO.setClientIp(clientIp);
        BaseResponse<Boolean> resp = smsCodeCommonApi.sendSmsCode(reqDTO);
        if (!resp.isSuccess()) {
            throw new ServerException(resp.getMsg(), resp.getCode());
        }
    }

    // ============ 私有方法 ============

    /** 账号密码校验 */
    private User authenticate(String username, String password) {
        User user =
                userRepository
                        .findByUsername(username)
                        .orElseThrow(
                                () ->
                                        new ServerException(
                                                AuthException.AUTH_LOGIN_BAD_CREDENTIALS));
        Asserts.isTrue(user.getPassword().matches(password, passwordEncryptionService))
                .throwException(AuthException.AUTH_LOGIN_BAD_CREDENTIALS);
        return user;
    }

    /**
     * 登录成功后统一：状态校验 → 记录登录信息 → 签发令牌 → 异步登录日志
     *
     * @param logType 登录方式（账号密码/短信/社交），写入登录日志
     */
    private OAuth2AccessToken createTokenAfterLoginSuccess(
            User user, String username, String loginIp, LoginLogTypeEnum logType) {
        validateUserStatus(user);
        if (loginIp != null) {
            user.recordLogin(loginIp);
            userRepository.save(user);
        }
        OAuth2AccessToken accessToken =
                oAuth2TokenDomainService.createAccessToken(
                        user.getUserId().getValue(),
                        UserTypeEnum.ADMIN.getValue(),
                        DEFAULT_CLIENT_ID,
                        null);
        // 异步记录登录成功日志（Kafka → infrabase 落库，不阻塞主流程）
        loginLogCommandHandler.recordLoginLog(
                user.getUserId().getValue(),
                UserTypeEnum.ADMIN.getValue(),
                username,
                logType,
                true,
                null,
                loginIp,
                null);
        log.info(
                "[createTokenAfterLoginSuccess] userId={}, username={}",
                user.getUserId().getValue(),
                username);
        return accessToken;
    }

    /** 校验验证码（RPC → infrabase） */
    private void verifyCaptcha(String scene, String captchaKey, String captchaVerification) {
        if (!captchaEnable) {
            return;
        }
        if (captchaKey == null || captchaVerification == null) {
            throw new ServerException(AuthException.AUTH_LOGIN_CAPTCHA_CODE_ERROR);
        }
        CaptchaVerifyReqDTO reqDTO = new CaptchaVerifyReqDTO();
        reqDTO.setScene(scene);
        reqDTO.setCaptchaKey(captchaKey);
        reqDTO.setCaptchaVerification(captchaVerification);
        BaseResponse<Boolean> resp = captchaCommonApi.verifyCaptcha(reqDTO);
        if (!resp.isSuccess() || !Boolean.TRUE.equals(resp.getData())) {
            throw new ServerException(AuthException.AUTH_LOGIN_CAPTCHA_CODE_ERROR);
        }
    }

    /** 校验短信验证码（RPC → infrabase，一次性消费） */
    private void verifySmsCode(String mobile, String code, Integer scene, String clientIp) {
        io.adana.infinite.framework.common.infrabase.sms.dto.SmsCodeUseReqDTO reqDTO =
                new io.adana.infinite.framework.common.infrabase.sms.dto.SmsCodeUseReqDTO();
        reqDTO.setMobile(mobile);
        reqDTO.setScene(scene);
        reqDTO.setCode(code);
        reqDTO.setClientIp(clientIp);
        BaseResponse<Boolean> resp = smsCodeCommonApi.useSmsCode(reqDTO);
        if (!resp.isSuccess() || !Boolean.TRUE.equals(resp.getData())) {
            throw new ServerException(AuthException.AUTH_SMS_CODE_ERROR);
        }
    }

    /** 风控前置检查（RPC → infrabase） */
    private void checkLoginRisk(String riskKey, String clientIp) {
        LoginRiskCheckReqDTO reqDTO = new LoginRiskCheckReqDTO();
        reqDTO.setUsername(riskKey);
        reqDTO.setClientIp(clientIp);
        BaseResponse<Boolean> resp = loginRiskCommonApi.checkLoginRisk(reqDTO);
        if (!resp.isSuccess()) {
            throw new ServerException(AuthException.AUTH_LOGIN_RISK_BLOCKED);
        }
    }

    /**
     * 风控键：租户模式下带租户前缀，不同租户的同名账号互不影响（A 租户的爆破不会锁住 B 租户的同名账号）
     *
     * <p>未开启租户功能时保持原有键值，兼容存量锁定记录。
     */
    private static String riskKey(String identifier) {
        Long tenantId = TenantContextHolder.getTenantId();
        return tenantId == null ? identifier : "t" + tenantId + ":" + identifier;
    }

    /** 记录登录结果（RPC → infrabase） */
    private void recordLoginResult(String riskKey, String clientIp, boolean success) {
        try {
            LoginRiskRecordReqDTO reqDTO = new LoginRiskRecordReqDTO();
            reqDTO.setUsername(riskKey);
            reqDTO.setClientIp(clientIp);
            reqDTO.setSuccess(success);
            loginRiskCommonApi.recordLoginResult(reqDTO);
        } catch (Exception e) {
            // 风控 RPC 失败不阻断登录主流程
            log.warn("[recordLoginResult] 风控 RPC 调用失败, riskKey={}", riskKey, e);
        }
    }

    /** 绑定社交用户（RPC → infrabase） */
    private void bindSocialUser(
            Long userId, Integer userType, Integer socialType, String code, String state) {
        SocialUserBindReqDTO reqDTO = new SocialUserBindReqDTO();
        reqDTO.setUserId(userId);
        reqDTO.setUserType(userType);
        reqDTO.setSocialType(socialType);
        reqDTO.setCode(code);
        reqDTO.setState(state);
        BaseResponse<String> resp = socialCommonApi.bindSocialUser(reqDTO);
        if (!resp.isSuccess()) {
            throw new ServerException(resp.getMsg(), resp.getCode());
        }
    }

    private void validateUserStatus(User user) {
        if (java.util.Objects.equals(UserStatusEnum.LOCKED.getCode(), user.getStatus())) {
            throw new ServerException(AuthException.AUTH_LOGIN_USER_LOCKED);
        }
        if (!user.isEnabled()) {
            throw new ServerException(AuthException.AUTH_LOGIN_USER_DISABLED);
        }
    }
}
