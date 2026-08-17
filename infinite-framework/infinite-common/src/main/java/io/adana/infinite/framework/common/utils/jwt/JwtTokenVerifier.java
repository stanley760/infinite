package io.adana.infinite.framework.common.utils.jwt;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.interfaces.RSAPublicKey;
import java.text.ParseException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * JWT 本地验签器（校验方共用：网关 / security-starter / system 双栈 RPC）
 *
 * <p>安全红线（不可妥协）：
 *
 * <ol>
 *   <li>算法固定 RS256，禁止从 header alg 取算法（防算法混淆 / alg:none）
 *   <li>必验 exp（时钟偏移 leeway 60s）、iss、tid
 *   <li>验签失败一律返回 {@code null}，不抛明细给调用方
 * </ol>
 *
 * @author stanley
 */
public class JwtTokenVerifier {

    private static final Logger log = LoggerFactory.getLogger(JwtTokenVerifier.class);

    /** 时钟偏移容忍 */
    private static final Duration DEFAULT_CLOCK_SKEW = Duration.ofSeconds(60);

    private final String issuer;
    private final JwtPublicKeyProvider publicKeyProvider;
    private final Duration clockSkew;

    public JwtTokenVerifier(String issuer, JwtPublicKeyProvider publicKeyProvider) {
        this(issuer, publicKeyProvider, DEFAULT_CLOCK_SKEW);
    }

    public JwtTokenVerifier(
            String issuer, JwtPublicKeyProvider publicKeyProvider, Duration clockSkew) {
        this.issuer = issuer;
        this.publicKeyProvider = publicKeyProvider;
        this.clockSkew = clockSkew;
    }

    /**
     * 验签并解析 claims
     *
     * @param token JWT access token
     * @return claims；任何校验失败（签名 / 算法 / 过期 / 错 iss / 缺 tid / 未知 kid）返回 {@code null}
     */
    public JwtTokenClaimsDTO verify(String token) {
        return verify(token, null);
    }

    /**
     * 验签并解析 claims（带 audience 校验，下游按需）
     *
     * @param token JWT access token
     * @param expectedAudience 期望的 aud（clientId）；{@code null} 表示不校验
     * @return claims；校验失败返回 {@code null}
     */
    public JwtTokenClaimsDTO verify(String token, String expectedAudience) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            // 红线 1：算法必须 RS256，忽略 header 自带的其他 alg
            if (!JWSAlgorithm.RS256.equals(jwt.getHeader().getAlgorithm())) {
                return null;
            }
            String kid = jwt.getHeader().getKeyID();
            if (kid == null || kid.isBlank()) {
                return null;
            }
            RSAPublicKey publicKey = publicKeyProvider.getByKid(kid);
            if (publicKey == null) {
                log.debug("[verify] 未知 kid({})，刷新后仍无对应公钥", kid);
                return null;
            }
            if (!jwt.verify(new RSASSAVerifier(publicKey))) {
                return null;
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            // 红线 2：iss / exp（leeway）/ tid
            if (!issuer.equals(claims.getIssuer())) {
                return null;
            }
            Date expiration = claims.getExpirationTime();
            if (expiration == null
                    || Instant.now().isAfter(expiration.toInstant().plus(clockSkew))) {
                return null;
            }
            Long tenantId = claims.getLongClaim(JwtTokenConstants.CLAIM_TENANT_ID);
            if (tenantId == null) {
                return null;
            }
            if (expectedAudience != null && !claims.getAudience().contains(expectedAudience)) {
                return null;
            }
            return toClaimsDTO(claims, tenantId);
        } catch (Exception e) {
            // 红线 3：不抛明细
            log.debug("[verify] 验签失败，原因({})", e.getMessage());
            return null;
        }
    }

    private JwtTokenClaimsDTO toClaimsDTO(JWTClaimsSet claims, Long tenantId)
            throws ParseException {
        JwtTokenClaimsDTO dto = new JwtTokenClaimsDTO();
        dto.setIssuer(claims.getIssuer());
        dto.setUserId(claims.getSubject() == null ? null : Long.valueOf(claims.getSubject()));
        dto.setUserType(claims.getIntegerClaim(JwtTokenConstants.CLAIM_USER_TYPE));
        dto.setTenantId(tenantId);
        dto.setClientId(
                claims.getAudience() == null || claims.getAudience().isEmpty()
                        ? null
                        : claims.getAudience().get(0));
        dto.setScopes(claims.getStringListClaim(JwtTokenConstants.CLAIM_SCOPES));
        dto.setTokenVersion(claims.getLongClaim(JwtTokenConstants.CLAIM_TOKEN_VERSION));
        dto.setJti(claims.getJWTID());
        dto.setExpiresTime(
                LocalDateTime.ofInstant(
                        claims.getExpirationTime().toInstant(), ZoneId.systemDefault()));
        return dto;
    }
}
