package io.adana.infinite.framework.common.utils.jwt;

import java.security.interfaces.RSAPublicKey;

/**
 * JWT 验签公钥获取器（校验方）
 *
 * <p>实现须本地缓存公钥，热路径取 key 不允许远程调用；未知 {@code kid} 时触发一次强制刷新后重试。
 *
 * @author stanley
 */
public interface JwtPublicKeyProvider {

    /**
     * 按 kid 取 RS256 验签公钥
     *
     * @param kid JWS header 中的 key id
     * @return 公钥；无此 kid（刷新后仍无）返回 {@code null}
     */
    RSAPublicKey getByKid(String kid);
}
