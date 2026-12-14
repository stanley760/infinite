package io.adana.infinite.gateway.filter.token;

import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import io.adana.infinite.framework.common.utils.jwt.JwtTokenClaimsDTO;
import io.adana.infinite.framework.common.utils.jwt.JwtTokenConstants;
import io.adana.infinite.framework.common.utils.jwt.JwtTokenVerifier;
import io.adana.infinite.framework.common.utils.jwt.TokenVersionSnapshotDTO;
import io.adana.infinite.gateway.utils.SecurityFrameworkUtil;
import io.adana.infinite.gateway.utils.WebFrameworkUtil;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Token 认证全局过滤器（JWT 本地验签架构）
 *
 * <p>本地验签（RS256，μs 级）→ Reactive Redis 比对 token:ver 快照（吊销检测，一次 GET）→ 注入 login-user header 转发下游。
 * 校验路径零远程服务调用，不再依赖 system 存活。
 *
 * <p>Redis 策略 fail-open：Redis 异常或快照缺失时跳过 ver 比对（仅验签放行），吊销延迟退化为 JWT TTL 兜底；Redis 正常时 ver
 * 不等即判已吊销，匿名放行（下游 401）。
 *
 * <p>租户：验签通过后，转发下游的 {@code tenant-id} 请求头一律改写为令牌中的 {@code tid}（与 login-user 头同样的防伪造策略）； 匿名请求（登录 /
 * 注册等）的 {@code tenant-id} 由租户安全过滤器校验。
 *
 * <p>Caffeine 缓存已删除：本地验签为微秒级 CPU 操作，缓存只会引入吊销脏窗口。
 *
 * @author stanley
 * @version 2.0
 * @date 2026-08-17
 */
@Slf4j
@Component
public class LoginTokenAuthFilter implements GlobalFilter, Ordered {

    /** LoginUser.info 中的昵称键，需与 security-starter LoginUser.INFO_KEY_NICKNAME 一致 */
    private static final String INFO_KEY_NICKNAME = "nickname";

    /** LoginUser.info 中的部门ID键，需与 security-starter LoginUser.INFO_KEY_DEPT_ID 一致 */
    private static final String INFO_KEY_DEPT_ID = "deptId";

    /** JWT 本地验签器（未配置 jwks-uri 时为 null，过滤器退化为透传匿名） */
    private final JwtTokenVerifier jwtTokenVerifier;

    /** Reactive Redis（ver 比对 + info 快照；缺失时 fail-open 仅验签） */
    private final ReactiveStringRedisTemplate stringRedisTemplate;

    /**
     * login-user header 签名密钥（{@code infinite.security.login-user.secret}， 与下游服务共享）；
     * 未配置时不签名（过渡期兼容），配置后下游仅信任带有效签名的 login-user
     */
    private final String loginUserSecret;

    public LoginTokenAuthFilter(
            ObjectProvider<JwtTokenVerifier> jwtTokenVerifier,
            ObjectProvider<ReactiveStringRedisTemplate> stringRedisTemplate,
            @Value("${infinite.security.login-user.secret:}") String loginUserSecret) {
        this.jwtTokenVerifier = jwtTokenVerifier.getIfAvailable();
        this.stringRedisTemplate = stringRedisTemplate.getIfAvailable();
        this.loginUserSecret = loginUserSecret;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // 移除 login-user 的请求头，避免伪造模拟
        exchange = SecurityFrameworkUtil.removeLoginUser(exchange);

        // 情况一，如果没有 Token 令牌，则直接继续 filter
        String token = SecurityFrameworkUtil.obtainAuthorization(exchange);
        if (StringUtils.isEmpty(token)) {
            return chain.filter(exchange);
        }

        // 情况二，本地验签（μs 级 CPU 操作，直接执行不切线程）
        if (jwtTokenVerifier == null) {
            // 未配置 jwks-uri：网关不校验，交由下游（security-starter 本地验签）处理
            return chain.filter(exchange);
        }
        JwtTokenClaimsDTO claims = jwtTokenVerifier.verify(token);
        if (claims == null) {
            // 验签失败（无效/过期/错 iss/缺 tid）：匿名放行，受保护接口由下游返回 401
            return chain.filter(exchange);
        }

        // 情况三，ver 比对（吊销检测）+ 构建登录用户；已吊销或无用户时匿名放行
        // 登录态请求的租户以令牌为准：覆盖客户端自报的 tenant-id，登录用户无法通过请求头切换租户
        ServerWebExchange finalExchange =
                WebFrameworkUtil.withTenantId(exchange, claims.getTenantId());
        return getLoginUser(claims)
                .flatMap(
                        user -> {
                            // 1. 设置登录用户到 exchange 上下文
                            SecurityFrameworkUtil.setLoginUser(finalExchange, user);
                            // 2. 序列化到 login-user 请求头（URL 编码 + HMAC 签名），转发下游
                            ServerWebExchange newExchange =
                                    finalExchange
                                            .mutate()
                                            .request(
                                                    builder ->
                                                            SecurityFrameworkUtil
                                                                    .setLoginUserHeader(
                                                                            builder,
                                                                            user,
                                                                            loginUserSecret))
                                            .build();
                            return chain.filter(newExchange);
                        })
                .switchIfEmpty(Mono.defer(() -> chain.filter(finalExchange)));
    }

    @Override
    public int getOrder() {
        return -100;
    }

    /**
     * ver 比对 + 构建登录用户
     *
     * <p>一次 GET token:ver:{userId}:{userType} 同时完成吊销比对与 info（nickname/deptId）注入。
     *
     * @return 登录用户；已吊销返回 {@code Mono.empty()}（匿名放行，下游 401）
     */
    private Mono<LoginUser> getLoginUser(JwtTokenClaimsDTO claims) {
        if (stringRedisTemplate == null) {
            // 未接入 Redis：fail-open，仅验签
            return Mono.just(buildUser(claims, null));
        }
        String key = JwtTokenConstants.tokenVerRedisKey(claims.getUserId(), claims.getUserType());
        return stringRedisTemplate
                .opsForValue()
                .get(key)
                .map(this::parseSnapshot)
                .onErrorResume(
                        ex -> {
                            // Redis 异常：fail-open，跳过 ver 比对（吊销退化为 TTL 兜底）
                            log.warn(
                                    "[getLoginUser] Redis 读取版本快照失败, userId={}, 原因({})",
                                    claims.getUserId(),
                                    ex.getMessage());
                            return Mono.empty();
                        })
                .defaultIfEmpty(new TokenVersionSnapshotDTO())
                .flatMap(
                        snapshot -> {
                            if (snapshot.getVer() != null
                                    && claims.getTokenVersion() != null
                                    && !snapshot.getVer().equals(claims.getTokenVersion())) {
                                // ver 不等：令牌已被吊销（登出/踢下线/泄露止损）
                                log.debug(
                                        "[getLoginUser] 令牌已吊销, userId={}, tokenVer={}, currentVer={}",
                                        claims.getUserId(),
                                        claims.getTokenVersion(),
                                        snapshot.getVer());
                                return Mono.empty();
                            }
                            return Mono.just(buildUser(claims, snapshot));
                        });
    }

    /** 解析快照 JSON（解析失败返回空快照，fail-open） */
    private TokenVersionSnapshotDTO parseSnapshot(String json) {
        try {
            TokenVersionSnapshotDTO snapshot =
                    JacksonUtil.parseToObject(json, TokenVersionSnapshotDTO.class);
            return snapshot != null ? snapshot : new TokenVersionSnapshotDTO();
        } catch (Exception e) {
            log.warn("[parseSnapshot] 解析版本快照失败, 原因({})", e.getMessage());
            return new TokenVersionSnapshotDTO();
        }
    }

    /** 基于验签 claims + 快照 info 构建登录用户 */
    private LoginUser buildUser(JwtTokenClaimsDTO claims, TokenVersionSnapshotDTO snapshot) {
        LoginUser user = new LoginUser();
        user.setId(claims.getUserId());
        user.setUserType(claims.getUserType());
        user.setTenantId(claims.getTenantId());
        user.setScopes(claims.getScopes());
        user.setExpiresTime(claims.getExpiresTime());
        // info 不进 JWT claims（改昵称等无需重签），由签发时写入的快照携带
        Map<String, String> info = new HashMap<>(4);
        if (snapshot != null) {
            if (snapshot.getNickname() != null) {
                info.put(INFO_KEY_NICKNAME, snapshot.getNickname());
            }
            if (snapshot.getDeptId() != null) {
                info.put(INFO_KEY_DEPT_ID, snapshot.getDeptId());
            }
        }
        user.setInfo(info);
        return user;
    }
}
