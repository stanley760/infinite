package io.adana.infinite.system.infrastructure.security;

import com.mybatisflex.core.query.QueryWrapper;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import io.adana.infinite.framework.common.utils.jwt.JwtPublicKeyProvider;
import io.adana.infinite.framework.common.utils.jwt.JwtTokenClaimsDTO;
import io.adana.infinite.framework.common.utils.jwt.JwtTokenSigner;
import io.adana.infinite.system.infrastructure.mapper.OAuth2JwtKeyMapper;
import io.adana.infinite.system.infrastructure.persistence.oauth2.OAuth2JwtKeyEntity;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

/**
 * JWT 密钥管理器（签发方 system 专属）
 *
 * <p>密钥来源优先级（集群安全）：
 *
 * <ol>
 *   <li>配置注入：{@code infinite.security.jwt.private-key}（生产推荐，经 KMS/环境变量注入）；
 *   <li>数据库共享密钥：未配置时从 {@code t_oauth2_jwt_key} 按 issuer 加载； 表中无记录则生成 2048 位 RS256 密钥对并落库（多节点并发插入由
 *       {@code uk_issuer} 唯一键仲裁，输者回读赢者密钥）， 全集群共享、重启不失效。
 * </ol>
 *
 * <p>懒加载说明：密钥在首次签发/JWKS 拉取时加载（非构造期），避免早于 DDL 自动建表（ApplicationReadyEvent）访问表。
 *
 * <p>kid：配置优先（轮换时更新），否则使用密钥指纹（RFC 7638 thumbprint）。公钥经 JWKS 端点暴露给校验方（网关 / security-starter）。
 *
 * <p>轮换策略：更换 private-key + key-id 配置后重启，或更新表中记录并刷新 kid；新 key 签发、旧 key 随校验方 JWKS 缓存刷新自然淘汰（最长 token
 * TTL 后全部失效）。
 *
 * @author stanley
 */
@Slf4j
@Component
public class JwtKeyManager implements JwtPublicKeyProvider {

    private final JwtIssuerProperties properties;

    private final OAuth2JwtKeyMapper jwtKeyMapper;

    private final String issuer;

    /** 密钥来源标记（日志用）：configured / db-shared / db-generated */
    private String keySource;

    private volatile boolean initialized;

    /** 当前签名密钥（含公私钥与 kid），懒加载 */
    private RSAKey signingKey;

    /** 公钥（加载时从 signingKey 提取缓存，避免每次验签抛检查异常） */
    private RSAPublicKey publicKey;

    private JwtTokenSigner signer;

    public JwtKeyManager(JwtIssuerProperties properties, OAuth2JwtKeyMapper jwtKeyMapper) {
        this.properties = properties;
        this.jwtKeyMapper = jwtKeyMapper;
        this.issuer = properties.getIssuer();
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
        ensureInitialized();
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
        ensureInitialized();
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
        ensureInitialized();
        if (!signingKey.getKeyID().equals(kid)) {
            return null;
        }
        return publicKey;
    }

    // ===== 内部：懒加载 =====

    private synchronized void ensureInitialized() {
        if (initialized) {
            return;
        }
        this.signingKey = loadKey();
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
                keySource);
        this.initialized = true;
    }

    private RSAKey loadKey() {
        // 1) 配置注入优先（KMS / 环境变量 / Nacos 加密配置）
        if (StringUtils.isNotBlank(properties.getPrivateKey())) {
            try {
                RSAPrivateKey privateKey = parsePrivateKey(properties.getPrivateKey());
                RSAPublicKey publicKey = derivePublicKey(privateKey);
                this.keySource = "configured";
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
        // 2) 集群共享密钥（数据库），首次启动自动生成并落库
        return loadOrCreateFromDatabase();
    }

    private RSAKey loadOrCreateFromDatabase() {
        OAuth2JwtKeyEntity existing = findByIssuer();
        if (existing == null) {
            try {
                RSAKey generated = generateKey();
                OAuth2JwtKeyEntity entity =
                        new OAuth2JwtKeyEntity()
                                .setIssuer(issuer)
                                .setKid(generated.getKeyID())
                                .setPrivateKey(toPkcs8Base64(generated))
                                .setStatus(1);
                jwtKeyMapper.insert(entity);
                this.keySource = "db-generated";
                log.info("[JwtKeyManager] 数据库无签名密钥, 已自动生成 2048 位 RS256 密钥并落库（全集群共享）");
                return generated;
            } catch (DuplicateKeyException e) {
                // 多节点并发竞争：另一节点先插入成功，回读共享密钥
                log.info("[JwtKeyManager] 密钥插入竞争失败（他节点已生成）, 回读共享密钥");
                existing = findByIssuer();
                if (existing == null) {
                    throw new IllegalStateException(
                            "[JwtKeyManager] 密钥竞争插入后仍未读到记录, issuer=" + issuer);
                }
            } catch (JOSEException e) {
                throw new IllegalStateException("[JwtKeyManager] 生成密钥对失败: " + e.getMessage(), e);
            }
        }
        this.keySource = "db-shared";
        try {
            RSAPrivateKey privateKey = parsePrivateKey(existing.getPrivateKey());
            RSAPublicKey publicKey = derivePublicKey(privateKey);
            return new RSAKey.Builder(publicKey)
                    .privateKey(privateKey)
                    .keyID(existing.getKid())
                    .build();
        } catch (Exception e) {
            throw new IllegalStateException(
                    "[JwtKeyManager] 加载数据库共享私钥失败（issuer="
                            + issuer
                            + ", kid="
                            + existing.getKid()
                            + "）: "
                            + e.getMessage(),
                    e);
        }
    }

    private OAuth2JwtKeyEntity findByIssuer() {
        try {
            return jwtKeyMapper.selectOneByQuery(QueryWrapper.create().where("issuer = ?", issuer));
        } catch (DataAccessException e) {
            throw new IllegalStateException(
                    "[JwtKeyManager] 读取 JWT 密钥表失败: 请确认表 t_oauth2_jwt_key 已创建"
                            + "（首次启动自动执行 db/schema/oauth2_jwt_key.sql, 需 infinite.mybatis.sql.enabled=true）"
                            + ", 或经 infinite.security.jwt.private-key 注入私钥: "
                            + e.getMessage(),
                    e);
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

    /** 生成 2048 位密钥对，kid 取公钥指纹（RFC 7638），与配置路径行为一致 */
    private RSAKey generateKey() throws JOSEException {
        RSAKey raw = new RSAKeyGenerator(2048).generate();
        String kid = raw.computeThumbprint().toString();
        return new RSAKey.Builder(raw.toRSAPublicKey())
                .privateKey(raw.toRSAPrivateKey())
                .keyID(kid)
                .build();
    }

    /** 私钥序列化为 PKCS#8 Base64（无 PEM 头），落库存储 */
    private String toPkcs8Base64(RSAKey key) throws JOSEException {
        return Base64.getEncoder().encodeToString(key.toRSAPrivateKey().getEncoded());
    }

    /** 解析 PKCS#8 PEM / Base64 私钥 */
    private RSAPrivateKey parsePrivateKey(String privateKey) throws Exception {
        String pem = privateKey.replaceAll("-----[A-Z ]+-----", "").replaceAll("\s", "");
        byte[] decoded = Base64.getDecoder().decode(pem);
        return (RSAPrivateKey)
                KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(decoded));
    }

    /** 从 CRT 私钥推导公钥（openssl 生成的 PKCS#8 RSA 私钥均为 CRT 形式） */
    private RSAPublicKey derivePublicKey(RSAPrivateKey privateKey) throws Exception {
        if (!(privateKey instanceof RSAPrivateCrtKey)) {
            throw new IllegalStateException(
                    "private-key 不是 CRT 形式, 无法推导公钥; 请使用 openssl genrsa 生成的 PKCS#8 私钥");
        }
        RSAPrivateCrtKey crtKey = (RSAPrivateCrtKey) privateKey;
        return (RSAPublicKey)
                KeyFactory.getInstance("RSA")
                        .generatePublic(
                                new RSAPublicKeySpec(
                                        crtKey.getModulus(), crtKey.getPublicExponent()));
    }
}
