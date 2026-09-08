package io.adana.infinite.framework.common.utils.jwt;

import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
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
                log.warn("[refresh] JWKS 拉取失败，uri({}) 返回状态码({})", jwksUri, response.statusCode());
                return;
            }
            Map<String, RSAPublicKey> newKeys = new HashMap<>();
            for (JWK jwk : JWKSet.parse(response.body()).getKeys()) {
                if (jwk instanceof RSAKey rsaKey) {
                    newKeys.put(rsaKey.getKeyID(), rsaKey.toRSAPublicKey());
                }
            }
            this.keys = Map.copyOf(newKeys);
            log.info("[refresh] JWKS 拉取成功，uri({}) key 数量({})", jwksUri, newKeys.size());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            // 保留旧公钥，等下一轮刷新
            log.warn("[refresh] JWKS 拉取异常，uri({}) 原因({})", jwksUri, e.getMessage());
        }
    }

    @Override
    public void close() {
        scheduler.shutdownNow();
    }
}
