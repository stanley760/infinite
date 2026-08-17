package io.adana.infinite.framework.common.utils.jwt;

import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.interfaces.RSAPrivateKey;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

/**
 * JWT 签发器（仅 system 签发方使用）
 *
 * <p>RS256 固定算法，kid 写入 JWS header 供校验方轮换定位。claims 布局见 docs/plan/jwt-local-verification.md §3.1。
 */
public class JwtTokenSigner {

    private final RSAPrivateKey privateKey;
    private final String keyId;

    public JwtTokenSigner(RSAPrivateKey privateKey, String keyId) {
        this.privateKey = privateKey;
        this.keyId = keyId;
    }

    /**
     * 签发 access token
     *
     * @param claims 载荷（jti / expiresTime 必填，expiresTime 来自 client.getAccessTokenValidity()）
     * @return 序列化后的 JWT
     */
    public String sign(JwtTokenClaimsDTO claims) throws Exception {
        Instant now = Instant.now();
        JWTClaimsSet.Builder builder =
                new JWTClaimsSet.Builder()
                        .issuer(claims.getIssuer())
                        .subject(String.valueOf(claims.getUserId()))
                        .audience(claims.getClientId())
                        .jwtID(claims.getJti())
                        .issueTime(Date.from(now))
                        .claim(JwtTokenConstants.CLAIM_USER_TYPE, claims.getUserType())
                        .claim(JwtTokenConstants.CLAIM_TENANT_ID, claims.getTenantId())
                        .claim(JwtTokenConstants.CLAIM_SCOPES, claims.getScopes())
                        .claim(JwtTokenConstants.CLAIM_TOKEN_VERSION, claims.getTokenVersion());
        LocalDateTime expiresTime = claims.getExpiresTime();
        if (expiresTime != null) {
            builder.expirationTime(
                    Date.from(expiresTime.atZone(ZoneId.systemDefault()).toInstant()));
        }
        SignedJWT jwt =
                new SignedJWT(
                        new JWSHeader.Builder(JWSAlgorithm.RS256)
                                .keyID(keyId)
                                .type(JOSEObjectType.JWT)
                                .build(),
                        builder.build());
        jwt.sign(new RSASSASigner(privateKey));
        return jwt.serialize();
    }
}
