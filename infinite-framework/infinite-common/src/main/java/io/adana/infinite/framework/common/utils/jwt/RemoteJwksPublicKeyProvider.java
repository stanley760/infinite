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
 * 远程 JWKS 公钥获取器：启动拉取 + 定时刷新 + 未知 kid 强制刷新
 *
 * <p>JWKS 端点由 system 暴露（GET /rpc-api/system/oauth2/jwks）。刷新失败保留旧公钥， 不清空缓存（JWKS 端点短暂不可用不影响已缓存 key
 * 的验签）。使用 JDK HttpClient，网关 （webflux）与下游服务（servlet）均可用，不依赖 Spring 上下文。
 *
 * @author stanley
 */
public class RemoteJwksPublicKeyProvider implements JwtPublicKeyProvider, AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(RemoteJwksPublicKeyProvider.class);

    private final URI jwksUri;
    private final HttpClient httpClient;
    private final ScheduledExecutorService scheduler;

    /** 不可变快照，刷新时整体替换 */
    private volatile Map<String, RSAPublicKey> keys = Map.of();

    public RemoteJwksPublicKeyProvider(String jwksUri, Duration refreshInterval) {
        this.jwksUri = URI.create(jwksUri);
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
        this.scheduler.scheduleWithFixedDelay(
                this::refresh,
                refreshInterval.toMillis(),
                refreshInterval.toMillis(),
                TimeUnit.MILLISECONDS);
    }

    @Override
    public RSAPublicKey getByKid(String kid) {
        RSAPublicKey key = keys.get(kid);
        if (key != null) {
            return key;
        }
        // 未知 kid：可能密钥刚轮换，强制刷新一次后重试
        refresh();
        return keys.get(kid);
    }

    private void refresh() {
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
