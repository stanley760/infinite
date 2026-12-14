package io.adana.infinite.system.interfaces.admin.auth;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.web.annotation.Idempotent;
import io.adana.infinite.framework.web.annotation.TenantIgnore;
import io.adana.infinite.framework.web.resolver.impl.IdempotentSpringELResolver;
import io.adana.infinite.security.config.security.SecurityProperties;
import io.adana.infinite.security.util.SecurityFrameworkUtil;
import io.adana.infinite.system.application.command.auth.AuthCommandHandler;
import io.adana.infinite.system.application.command.auth.query.AuthQueryHandler;
import io.adana.infinite.system.domain.exception.AuthException;
import io.adana.infinite.system.domain.model.aggregate.OAuth2AccessToken;
import io.adana.infinite.system.dto.response.AuthPermissionInfoRespVO;
import io.adana.infinite.system.interfaces.admin.auth.vo.AuthLoginReqVO;
import io.adana.infinite.system.interfaces.admin.auth.vo.AuthLoginRespVO;
import io.adana.infinite.system.interfaces.admin.auth.vo.AuthRegisterReqVO;
import io.adana.infinite.system.interfaces.admin.auth.vo.AuthSendSmsReqVO;
import io.adana.infinite.system.interfaces.admin.auth.vo.AuthSmsLoginReqVO;
import io.adana.infinite.system.interfaces.admin.auth.vo.AuthSocialBindListRespVO;
import io.adana.infinite.system.interfaces.admin.auth.vo.AuthSocialBindReqVO;
import io.adana.infinite.system.interfaces.admin.auth.vo.AuthSocialLoginReqVO;
import io.adana.infinite.system.interfaces.admin.auth.vo.AuthSocialUnbindReqVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.PermitAll;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证控制器
 *
 * <p>提供管理后台登录（密码/社交/短信）、注册、注销、刷新令牌、获取权限信息接口。 验证码与社交登录通过 Dubbo RPC 调用 {@code infinite-infrabase-biz}
 * 实现，与业务解耦。
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/system/auth")
@RequiredArgsConstructor
@Tag(name = "认证管理", description = "登录/注销/刷新令牌/权限信息")
public class AuthController {

    private final AuthCommandHandler authCommandHandler;
    private final AuthQueryHandler authQueryHandler;
    private final SecurityProperties securityProperties;

    @PostMapping("/login")
    @PermitAll
    @Operation(summary = "账号密码登录（含验证码 + 可选社交绑定）")
    public BaseResponse<AuthLoginRespVO> login(
            @Valid @RequestBody AuthLoginReqVO reqVO, HttpServletRequest request) {
        OAuth2AccessToken token =
                authCommandHandler.handleLogin(
                        reqVO, request.getRemoteAddr(), request.getHeader("User-Agent"));
        return BaseResponse.success(toLoginRespVO(token));
    }

    @PostMapping("/social-login")
    @PermitAll
    @Operation(summary = "社交登录")
    @Idempotent(
            argument = "#reqVO.code",
            message = "登录请求重复提交，请稍后重试",
            argsResolver = IdempotentSpringELResolver.class)
    public BaseResponse<AuthLoginRespVO> socialLogin(
            @Valid @RequestBody AuthSocialLoginReqVO reqVO, HttpServletRequest request) {
        OAuth2AccessToken token = authCommandHandler.handleSocialLogin(reqVO, request);
        return BaseResponse.success(toLoginRespVO(token));
    }

    @GetMapping("/social-auth-url")
    @PermitAll
    @Operation(summary = "获取第三方平台授权链接（含 state 防 CSRF）")
    @Parameter(name = "type", description = "社交平台类型", required = true, example = "10")
    public BaseResponse<String> getSocialAuthUrl(@RequestParam("type") Integer type) {
        return BaseResponse.success(authCommandHandler.handleSocialAuthUrl(type));
    }

    @PostMapping("/social-bind")
    @Operation(summary = "绑定社交账号（登录态，个人中心）")
    public BaseResponse<Boolean> socialBind(@Valid @RequestBody AuthSocialBindReqVO reqVO) {
        authCommandHandler.handleSocialBind(
                requireLoginUserId(), reqVO.getType(), reqVO.getCode(), reqVO.getState());
        return BaseResponse.success(true);
    }

    @DeleteMapping("/social-unbind")
    @Operation(summary = "解绑社交账号（需验证当前密码）")
    public BaseResponse<Boolean> socialUnbind(@Valid @RequestBody AuthSocialUnbindReqVO reqVO) {
        authCommandHandler.handleSocialUnbind(
                requireLoginUserId(), reqVO.getType(), reqVO.getPassword());
        return BaseResponse.success(true);
    }

    @GetMapping("/social-bind-list")
    @Operation(summary = "获取当前用户已绑定的社交账号列表")
    public BaseResponse<List<AuthSocialBindListRespVO>> getSocialBindList() {
        return BaseResponse.success(authCommandHandler.handleSocialBindList(requireLoginUserId()));
    }

    @PostMapping("/send-sms-code")
    @PermitAll
    @Operation(summary = "发送短信验证码（图形验证码前置 + 60s 频控）")
    public BaseResponse<Boolean> sendSmsCode(
            @Valid @RequestBody AuthSendSmsReqVO reqVO, HttpServletRequest request) {
        authCommandHandler.handleSendSmsCode(reqVO, request.getRemoteAddr());
        return BaseResponse.success(true);
    }

    @PostMapping("/sms-login")
    @PermitAll
    @Operation(summary = "短信登录")
    public BaseResponse<AuthLoginRespVO> smsLogin(
            @Valid @RequestBody AuthSmsLoginReqVO reqVO, HttpServletRequest request) {
        OAuth2AccessToken token = authCommandHandler.handleSmsLogin(reqVO, request);
        return BaseResponse.success(toLoginRespVO(token));
    }

    @PostMapping("/register")
    @PermitAll
    @Operation(summary = "注册")
    @Idempotent(
            argument = "#reqVO.username",
            message = "注册请求重复提交，请稍后重试",
            argsResolver = IdempotentSpringELResolver.class)
    public BaseResponse<AuthLoginRespVO> register(
            @Valid @RequestBody AuthRegisterReqVO reqVO, HttpServletRequest request) {
        OAuth2AccessToken token = authCommandHandler.handleRegister(reqVO, request);
        return BaseResponse.success(toLoginRespVO(token));
    }

    @PostMapping("/logout")
    @PermitAll
    @Operation(summary = "注销")
    public BaseResponse<Boolean> logout(HttpServletRequest request) {
        String token =
                SecurityFrameworkUtil.obtainAuthorization(
                        request,
                        securityProperties.getTokenHeader(),
                        securityProperties.getTokenParameter());
        if (token != null && !token.isEmpty()) {
            authCommandHandler.handleLogout(token);
        }
        return BaseResponse.success(true);
    }

    @PostMapping("/refresh-token")
    @PermitAll
    @TenantIgnore
    @Operation(summary = "刷新访问令牌")
    @Idempotent(
            argument = "#refreshToken",
            message = "刷新请求重复提交，请稍后重试",
            argsResolver = IdempotentSpringELResolver.class)
    public BaseResponse<AuthLoginRespVO> refreshToken(
            @Parameter(description = "刷新令牌") @RequestParam("refreshToken") String refreshToken) {
        OAuth2AccessToken token = authCommandHandler.handleRefreshToken(refreshToken);
        return BaseResponse.success(toLoginRespVO(token));
    }

    @GetMapping("/get-permission-info")
    @Operation(summary = "获取当前用户权限信息")
    public BaseResponse<AuthPermissionInfoRespVO> getPermissionInfo() {
        Long userId = SecurityFrameworkUtil.getLoginUserId();
        if (userId == null) {
            throw new ServerException(
                    AuthException.AUTH_TOKEN_INVALID.getMsg(),
                    AuthException.AUTH_TOKEN_INVALID.getCode());
        }
        return BaseResponse.success(authQueryHandler.getPermissionInfo(userId).orElse(null));
    }

    private Long requireLoginUserId() {
        Long userId = SecurityFrameworkUtil.getLoginUserId();
        if (userId == null) {
            throw new ServerException(
                    AuthException.AUTH_TOKEN_INVALID.getMsg(),
                    AuthException.AUTH_TOKEN_INVALID.getCode());
        }
        return userId;
    }

    private AuthLoginRespVO toLoginRespVO(OAuth2AccessToken token) {
        AuthLoginRespVO respVO = new AuthLoginRespVO();
        respVO.setUserId(token.getUserId());
        respVO.setAccessToken(token.getAccessToken());
        respVO.setRefreshToken(token.getRefreshToken());
        respVO.setExpiresTime(token.getExpiresTime());
        return respVO;
    }
}
