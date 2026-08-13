package io.adana.infinite.gateway.filter.token;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.interfaces.KeyValue;
import io.adana.infinite.framework.common.system.oauth2.OAuth2TokenCommonApi;
import io.adana.infinite.framework.common.system.oauth2.dto.OAuth2AccessTokenCheckRespDTO;
import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import io.adana.infinite.gateway.utils.SecurityFrameworkUtil;
import io.adana.infinite.gateway.utils.WebFrameworkUtil;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cloud.client.loadbalancer.reactive.ReactorLoadBalancerExchangeFilterFunction;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import tools.jackson.core.type.TypeReference;

/**
 * Token 认证全局过滤器。
 *
 * <p>检查请求中的 Token 令牌是否合法，解析对应的用户信息并通过 Header 转发给下游服务。
 *
 * <p>使用 Caffeine 缓存已验证的用户信息，避免每次请求都调用远程 Token 校验服务。 缓存 key 为 {@code (tenantId, token)}，缓存 1
 * 分钟后过期刷新。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-06-26 14:47
 */
@Slf4j
@Component
public class LoginTokenAuthFilter implements GlobalFilter, Ordered {

    private final WebClient webClient;

    private static final LoginUser LOGIN_USER_EMPTY = new LoginUser();

    private static final TypeReference<BaseResponse<OAuth2AccessTokenCheckRespDTO>>
            CHECK_RESULT_TYPE_REFERENCE = new TypeReference<>() {};

    /**
     * 登录用户缓存。
     *
     * <p>使用 Caffeine 替代 Guava LoadingCache，避免在 Reactive 线程中调用 {@code .block()} 阻塞事件循环。 Caffeine
     * 的手动缓存模式（put/getIfPresent）天然适配响应式编程：先查缓存，miss 时发起 Reactive 请求， 拿到结果后写入缓存。
     */
    private final Cache<KeyValue<Long, String>, LoginUser> loginUserCache =
            Caffeine.newBuilder()
                    .maximumSize(10_000)
                    .expireAfterWrite(Duration.ofMinutes(1))
                    .build();

    public LoginTokenAuthFilter(ReactorLoadBalancerExchangeFilterFunction function) {
        this.webClient = WebClient.builder().filter(function).build();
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

        // 情况二，如果有 Token 令牌，则解析对应 userId、userType、tenantId 等字段，并通过 Header 转发给服务
        // 重要说明：defaultIfEmpty 作用，保证 Mono.empty() 情况，可以继续执行 `flatMap 的
        // chain.filter(exchange)` 逻辑，避免返回给前端空的 Response！！
        ServerWebExchange finalExchange = exchange;
        return getLoginUser(exchange, token)
                .defaultIfEmpty(LOGIN_USER_EMPTY)
                .flatMap(
                        user -> {
                            // 1. 无用户，直接 filter 继续请求
                            if (user == LOGIN_USER_EMPTY
                                    || // 下面 expiresTime 的判断，为了解决 token 实际已经过期的情况
                                    user.getExpiresTime() == null
                                    || user.getExpiresTime().isBefore(LocalDateTime.now())) {
                                return chain.filter(finalExchange);
                            }

                            // 2.1 有用户，则设置登录用户
                            SecurityFrameworkUtil.setLoginUser(finalExchange, user);
                            // 2.2 将 user 并设置到 login-user 的请求头，使用 json 存储值
                            ServerWebExchange newExchange =
                                    finalExchange
                                            .mutate()
                                            .request(
                                                    builder ->
                                                            SecurityFrameworkUtil
                                                                    .setLoginUserHeader(
                                                                            builder, user))
                                            .build();
                            return chain.filter(newExchange);
                        });
    }

    @Override
    public int getOrder() {
        return -100;
    }

    /**
     * 获取登录用户信息。
     *
     * <p>先从 Caffeine 缓存查找，缓存未命中则发起 Reactive 请求调用远程 Token 校验服务， 成功后写入缓存。 全程不调用 {@code .block()}，不阻塞
     * Netty 事件循环线程。
     */
    private Mono<LoginUser> getLoginUser(ServerWebExchange exchange, String token) {
        Long tenantId = WebFrameworkUtil.getTenantId(exchange);
        KeyValue<Long, String> cacheKey =
                new KeyValue<Long, String>().setKey(tenantId).setValue(token);

        // 1. 查缓存
        LoginUser cachedUser = loginUserCache.getIfPresent(cacheKey);
        if (cachedUser != null) {
            return Mono.just(cachedUser);
        }

        // 2. 缓存未命中，Reactive 请求远程服务
        return checkAccessToken(tenantId, token)
                .map(this::buildUser)
                .flatMap(
                        remoteUser -> {
                            if (remoteUser != null) {
                                loginUserCache.put(cacheKey, remoteUser);
                                return Mono.just(remoteUser);
                            }
                            return Mono.empty();
                        });
    }

    /**
     * 调用远程 Token 校验服务。
     *
     * <p>添加 {@code onErrorResume} 处理远程服务不可用的情况，避免 500 错误直接抛给上游。
     */
    // todo 当前系统仅存在dubbo rpc
    private Mono<String> checkAccessToken(Long tenantId, String token) {
        return webClient
                .get()
                .uri(
                        OAuth2TokenCommonApi.URL_CHECK,
                        uriBuilder -> uriBuilder.queryParam("accessToken", token).build())
                .headers(httpHeaders -> WebFrameworkUtil.setTenantIdHeader(tenantId, httpHeaders))
                .retrieve()
                .bodyToMono(String.class)
                .onErrorResume(
                        ex -> {
                            log.warn(
                                    "[checkAccessToken] Failed to check access token for tenantId={}: {}",
                                    tenantId,
                                    ex.getMessage());
                            return Mono.empty();
                        });
    }

    /**
     * 根据远程响应构建 LoginUser。
     *
     * <p>添加日志记录解析失败和响应错误的情况，便于排查问题。
     */
    private LoginUser buildUser(String body) {
        if (StringUtils.isBlank(body)) {
            log.debug("[buildUser] Empty response body, return null");
            return null;
        }

        BaseResponse<OAuth2AccessTokenCheckRespDTO> response;
        try {
            response = JacksonUtil.parseToObject(body, CHECK_RESULT_TYPE_REFERENCE);
        } catch (Exception e) {
            log.warn("[buildUser] Failed to parse token check response: {}", e.getMessage());
            return null;
        }

        if (response == null) {
            log.debug("[buildUser] Parsed response is null");
            return null;
        }
        if (response.isError()) {
            // 特殊情况：令牌已经过期（code = 401），需要返回 LOGIN_USER_EMPTY，
            // 避免 Token 一直因为缓存被误判为有效
            if (Objects.equals(response.getCode(), HttpStatus.UNAUTHORIZED.value())) {
                return LOGIN_USER_EMPTY;
            }
            log.debug(
                    "[buildUser] Token check failed, code={}, msg={}",
                    response.getCode(),
                    response.getMsg());
            return null;
        }

        // 创建登录用户
        OAuth2AccessTokenCheckRespDTO tokenInfo = response.getData();
        if (tokenInfo == null) {
            log.debug("[buildUser] Token check response data is null");
            return null;
        }
        return new LoginUser()
                .setId(tokenInfo.getUserId())
                .setUserType(tokenInfo.getUserType())
                // 额外的用户信息
                .setInfo(tokenInfo.getUserInfo())
                .setTenantId(tokenInfo.getTenantId())
                .setScopes(tokenInfo.getScopes())
                .setExpiresTime(tokenInfo.getExpiresTime());
    }
}
