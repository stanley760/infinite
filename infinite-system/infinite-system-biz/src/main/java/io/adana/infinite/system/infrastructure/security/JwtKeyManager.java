package io.adana.infinite.system.infrastructure.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import io.adana.infinite.framework.common.utils.jwt.JwtPublicKeyProvider;
import io.adana.infinite.framework.common.utils.jwt.JwtTokenClaimsDTO;
import io.adana.infinite.framework.common.utils.jwt.JwtTokenSigner;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * JWT 密钥管理器（签发方 system 专属）
 *
 * <p>启动时加载配置私钥；未配置则生成临时密钥对（开发兜底，重启即全量失效）。 kid 优先取配置（轮换时更新）， 否则使用密钥指纹（RFC 7638 thumbprint）。公钥经 JWKS
 * 端点暴露给校验方（网关 / security-starter）。
 *
 * <p>轮换策略：更换 private-key + key-id 配置后重启，新 key 签发、旧 key 随校验方 JWKS 缓存刷新自然淘汰 （最长 token TTL 后全部失效）。
 */
@Slf4j
@Component
public class JwtKeyManager implements JwtPublicKeyProvider {

    private final String issuer;

    /** 当前签名密钥（含公私钥与 kid） */
    private final RSAKey signingKey;

    /** 公钥（构造时从 signingKey 提取缓存，避免每次验签抛检查异常） */
    private final RSAPublicKey publicKey;

    private final JwtTokenSigner signer;

    public JwtKeyManager(JwtIssuerProperties properties) {
        this.issuer = properties.getIssuer();
        this.signingKey = loadKey(properties);
        try {
            this.publicKey = signingKey.toRSAPublicKey();
            this.signer = new JwtTokenSigner(signingKey.toRSAPrivateKey(), signingKey.getKeyID());
        } catch (JOSEException e) {
            throw new IllegalStateException("[JwtKeyManager] 提取签名密钥公私钥失败: " + e.getMessage(), e);
        }
        log.info(
                "[JwtKeyManager] 初始化完成, issuer({}), kid({}), keySource({})",
                issuer,
                signingKey.getKeyID(),
                StringUtils.isBlank(properties.getPrivateKey())
                        ? "generated-ephemeral"
                        : "configured");
    }

    /** 签发方标识（iss claim），校验方必须比对一致值 */
    public String getIssuer() {
        return issuer;
    }

    /**
     * 签发 access token（RS256 固定算法）
     *
     * @param claims 载荷（jti / expiresTime 必填，expiresTime 来自 client.getAccessTokenValidity()）
     * @return 序列化后的 JWT
     * @throws JOSEException 签名失败（私钥异常 / claims 非法）
     */
    public String sign(JwtTokenClaimsDTO claims) throws JOSEException {
        try {
            return signer.sign(claims);
        } catch (JOSEException e) {
            throw e;
        } catch (Exception e) {
            throw new JOSEException("JWT sign failed: " + e.getMessage(), e);
        }
    }

    /** 公钥集合（JWKS 格式，仅含公钥），供 JWKS 端点暴露 */
    public JWKSet jwkSet() {
        return new JWKSet(signingKey.toPublicJWK());
    }

    /**
     * 按 kid 取公钥（system 自身本地验签用，不走 JWKS HTTP）
     *
     * @param kid 密钥编号
     * @return 公钥；不匹配返回 null
     */
    @Override
    public RSAPublicKey getByKid(String kid) {
        if (!signingKey.getKeyID().equals(kid)) {
            return null;
        }
        return publicKey;
    }

    // ===== 内部 =====

    private RSAKey loadKey(JwtIssuerProperties properties) {
        if (StringUtils.isNotBlank(properties.getPrivateKey())) {
            try {
                RSAPrivateKey privateKey = parsePrivateKey(properties.getPrivateKey());
                RSAPublicKey publicKey = derivePublicKey(privateKey);
                return new RSAKey.Builder(publicKey)
                        .privateKey(privateKey)
                        .keyID(resolveKeyId(properties, publicKey))
                        .build();
            } catch (IllegalStateException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException(
                        "[JwtKeyManager] 加载 infinite.security.jwt.private-key 失败: "
                                + e.getMessage(),
                        e);
            }
        }
        log.warn("[JwtKeyManager] 未配置 private-key, 生成临时 RS256 密钥对（仅限开发环境; 生产必须经 KMS/环境变量注入）");
        try {
            return new RSAKeyGenerator(2048).generate();
        } catch (JOSEException e) {
            throw new IllegalStateException("[JwtKeyManager] 生成临时密钥对失败: " + e.getMessage(), e);
        }
    }

    /** kid：配置优先，否则用公钥指纹（RFC 7638） */
    private String resolveKeyId(JwtIssuerProperties properties, RSAPublicKey publicKey) {
        if (StringUtils.isNotBlank(properties.getKeyId())) {
            return properties.getKeyId();
        }
        try {
            return new RSAKey.Builder(publicKey).build().computeThumbprint().toString();
        } catch (JOSEException e) {
            throw new IllegalStateException("[JwtKeyManager] 计算密钥指纹失败: " + e.getMessage(), e);
        }
    }

    /** 解析 PKCS#8 PEM / Base64 私钥 */
    private RSAPrivateKey parsePrivateKey(String privateKey) throws Exception {
        String pem = privateKey.replaceAll("-----[A-Z ]+-----", "").replaceAll("\\s", "");
        byte[] decoded = Base64.getDecoder().decode(pem);
        return (RSAPrivateKey)
                KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(decoded));
    }

    /** 从 CRT 私钥推导公钥（openssl 生成的 PKCS#8 RSA 私钥均为 CRT 形式） */
    private RSAPublicKey derivePublicKey(RSAPrivateKey privateKey) throws Exception {
        if (!(privateKey instanceof RSAPrivateCrtKey)) {
            throw new IllegalStateException(
                    "private-key 不是 CRT 形式, 无法推导公钥; 请使用 openssl genrsa 生成的 PKCS#8 私钥, 或改配临时密钥模式");
        }
        RSAPrivateCrtKey crtKey = (RSAPrivateCrtKey) privateKey;
        return (RSAPublicKey)
                KeyFactory.getInstance("RSA")
                        .generatePublic(
                                new RSAPublicKeySpec(
                                        crtKey.getModulus(), crtKey.getPublicExponent()));
    }
}
