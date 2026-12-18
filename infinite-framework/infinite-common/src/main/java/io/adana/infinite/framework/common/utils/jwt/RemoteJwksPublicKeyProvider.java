package io.adana.infinite.framework.common.utils.jwt;

import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import java.net.ConnectException;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 远程 JWKS 公钥获取器：启动拉取 + 定时刷新 + 未知 kid 强制刷新（节流）
 *
 * <p>JWKS 端点由 system 暴露（GET /rpc-api/system/oauth2/jwks）。刷新失败保留旧公钥， 不清空缓存（JWKS 端点短暂不可用不影响已缓存 key
 * 的验签）。使用 JDK HttpClient，网关 （webflux）与下游服务（servlet）均可用，不依赖 Spring 上下文。
 *
 * <p>刷新策略：
 *
 * <ul>
 *   <li>冷启动退避：缓存为空时按短间隔（{@value #RETRY_INTERVAL_SECONDS}s）重试，避免校验方先于 system
 *       启动时空窗期长达一个刷新周期；首次成功后切换常规周期
 *   <li>常规刷新：缓存就绪后按 refreshInterval 定期刷新（与旧 scheduleWithFixedDelay 语义一致， 失败等下一周期）
 *   <li>kid 未命中强制刷新：可能密钥刚轮换，刷新后重试；带最小间隔节流 + 串行化， 防止攻击者喷射伪造 kid 触发 refresh storm
 * </ul>
 *
 * @author stanley
 */
public class RemoteJwksPublicKeyProvider implements JwtPublicKeyProvider, AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(RemoteJwksPublicKeyProvider.class);

    /** 冷启动空缓存的短退避重试间隔（秒） */
    private static final long RETRY_INTERVAL_SECONDS = 5;

    /** 未知 kid 强制刷新的最小间隔（秒），防 refresh storm */
    private static final long FORCED_REFRESH_MIN_INTERVAL_SECONDS = 10;

    private final URI jwksUri;
    private final HttpClient httpClient;
    private final ScheduledExecutorService scheduler;
    private final long refreshIntervalMillis;

    /** 不可变快照，刷新时整体替换 */
    private volatile Map<String, RSAPublicKey> keys = Map.of();

    /** 上次刷新尝试时间（毫秒 epoch），常规周期与退避共用 */
    private volatile long lastAttemptAt = 0L;

    /** 上次因未知 kid 强制刷新的时间（毫秒 epoch） */
    private volatile long lastForcedRefreshAt = 0L;

    /** 强制刷新串行化锁（同时充当在途刷新的汇合点） */
    private final Object refreshLock = new Object();

    /** 连续失败次数：用于恢复日志；仅在 refresh() 内读写，竞争无害 */
    private volatile int consecutiveFailures = 0;

    /** 冷启动详细指引只打一次，避免 system 未启动期间每 5 秒刷一份长报告 */
    private final AtomicBoolean coldStartHintLogged = new AtomicBoolean(false);

    public RemoteJwksPublicKeyProvider(String jwksUri, Duration refreshInterval) {
        this.jwksUri = URI.create(jwksUri);
        this.refreshIntervalMillis = refreshInterval.toMillis();
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        // 启动拉取：失败不抛出，交给定时刷新重试（校验方可能在 system 之前启动）
        refresh();
        this.scheduler =
                Executors.newSingleThreadScheduledExecutor(
                        runnable -> {
                            Thread thread = new Thread(runnable, "jwks-public-key-refresh");
                            thread.setDaemon(true);
                            return thread;
                        });
        // 短周期 tick：空缓存时退避重试；缓存就绪后按常规周期刷新
        this.scheduler.scheduleWithFixedDelay(
                this::tick, RETRY_INTERVAL_SECONDS, RETRY_INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

    @Override
    public RSAPublicKey getByKid(String kid) {
        RSAPublicKey key = keys.get(kid);
        if (key != null) {
            return key;
        }
        // 未知 kid：可能密钥刚轮换，强制刷新一次后重试。
        // 节流 + 串行化：同一时间窗内仅触发一次远程刷新，后续请求等待在途刷新结果即可，
        // 防止攻击者喷射伪造 kid 把 JWKS 端点打成 refresh storm。
        synchronized (refreshLock) {
            if (System.currentTimeMillis() - lastForcedRefreshAt
                    >= FORCED_REFRESH_MIN_INTERVAL_SECONDS * 1000) {
                lastForcedRefreshAt = System.currentTimeMillis();
                refresh();
            }
        }
        return keys.get(kid);
    }

    /** 定时 tick：空缓存短退避重试；缓存就绪后按常规周期刷新 */
    private void tick() {
        if (keys.isEmpty()) {
            refresh();
            return;
        }
        if (System.currentTimeMillis() - lastAttemptAt >= refreshIntervalMillis) {
            refresh();
        }
    }

    private void refresh() {
        lastAttemptAt = System.currentTimeMillis();
        try {
            HttpRequest request =
                    HttpRequest.newBuilder(jwksUri).timeout(Duration.ofSeconds(10)).GET().build();
            HttpResponse<String> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                consecutiveFailures++;
                log.warn("[refresh] JWKS 拉取失败，uri({}) 返回状态码({})", jwksUri, response.statusCode());
                logColdStartHintIfFirstFailure("HTTP " + response.statusCode(), false);
                return;
            }
            Map<String, RSAPublicKey> newKeys = new HashMap<>();
            for (JWK jwk : JWKSet.parse(response.body()).getKeys()) {
                if (jwk instanceof RSAKey rsaKey) {
                    newKeys.put(rsaKey.getKeyID(), rsaKey.toRSAPublicKey());
                }
            }
            this.keys = Map.copyOf(newKeys);
            if (consecutiveFailures > 0) {
                log.info(
                        "[refresh] JWKS 拉取已恢复，uri({}) key 数量({})（此前连续失败 {} 次）",
                        jwksUri,
                        newKeys.size(),
                        consecutiveFailures);
            } else {
                log.info("[refresh] JWKS 拉取成功，uri({}) key 数量({})", jwksUri, newKeys.size());
            }
            consecutiveFailures = 0;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            consecutiveFailures++;
            // 保留旧公钥，等下一轮刷新。打 e.toString() 而非 getMessage()：
            // ConnectException（连接被拒）的 message 为 null，原先只打 message 会得到"原因(null)"，无法排障
            log.warn("[refresh] JWKS 拉取异常，uri({}) 原因({})", jwksUri, e.toString());
            // 连接类异常 = 端点不可达（多为 system 未启动）；其余（如 200 但响应体非 JWKS
            // 的 ParseException）= 端点在线、响应异常，两者的排障方向完全不同，提示必须区分
            boolean unreachable =
                    e instanceof ConnectException
                            || e instanceof UnknownHostException
                            || e instanceof HttpConnectTimeoutException;
            logColdStartHintIfFirstFailure(e.toString(), unreachable);
        }
    }

    /**
     * 冷启动（缓存为空）首次拉取失败时打一次性详细指引，按失败类型区分文案：
     *
     * <ul>
     *   <li>不可达（连接被拒/DNS 失败/连接超时）→ 最常见是 system 未启动，就绪后可自愈
     *   <li>在线但响应异常（非 200，或 200 但响应体不是 JWKS）→ 响应被包装/拦截或路径错误， 重启 system 不会修复，不能承诺"就绪后自动恢复"
     * </ul>
     *
     * <p>缓存已有公钥时的刷新失败不打（旧 key 仍可验签，影响有限，常规 warn 已足够）。
     */
    private void logColdStartHintIfFirstFailure(String cause, boolean unreachable) {
        if (!keys.isEmpty() || !coldStartHintLogged.compareAndSet(false, true)) {
            return;
        }
        if (unreachable) {
            log.warn(
                    "[refresh] JWKS 端点不可达（{}），最常见原因是 infinite-system 尚未启动：\n"
                            + "  端点: {}\n"
                            + "  影响: 缓存中没有公钥，JWT 验签不可用（需要登录的请求返回 401）\n"
                            + "  建议: 先启动 infinite-system，或执行 bash deploy/start-local.sh 拉起全部应用\n"
                            + "  自愈: 本组件每 {} 秒自动重试，system 就绪后自动恢复，无需重启本应用",
                    cause,
                    jwksUri,
                    RETRY_INTERVAL_SECONDS);
        } else {
            log.warn(
                    "[refresh] JWKS 端点在线但响应异常（{}）：\n"
                            + "  端点: {}\n"
                            + "  影响: 缓存中没有公钥，JWT 验签不可用（需要登录的请求返回 401）\n"
                            + "  常见原因: 响应被全局响应体包装、被租户/鉴权过滤器拦截（HTTP 200 + 错误 JSON），或端点路径配置错误\n"
                            + "  建议: 用 curl 直接访问端点，确认返回标准 JWKS（含 keys 数组）；此问题不会因 system 重启/就绪而自愈\n"
                            + "  重试: 本组件每 {} 秒仍会自动重试",
                    cause,
                    jwksUri,
                    RETRY_INTERVAL_SECONDS);
        }
    }

    @Override
    public void close() {
        scheduler.shutdownNow();
    }
}
