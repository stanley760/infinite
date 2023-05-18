package io.adana.infinite.common.web.utils;

import io.adana.infinite.common.dependencies.domain.consts.CommonConstant;
import io.adana.infinite.common.dependencies.utils.CommonUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * @author simon
 * @date 2020/8/6 14:06
 * @description jwt 生成token
 */
@ConfigurationProperties(prefix = "infinite.jwt")
@Component
@Data
@Slf4j
public class JwtUtil {

    /**
     * secret key
     */
    private static String secret;
    /**
     * expire date [the unit in seconds.]
     */
    private static Long expiration;
    /**
     * token header.
     */
    private static String header;

    /**
     * 根据用户信息生成token
     *
     * @param subject user information
     * @return token
     */
    public static String generateToken(String subject) {
        Map<String, Object> claims = new HashMap<>(8);
        claims.put(Claims.SUBJECT, subject);
        claims.put(Claims.ISSUER, CommonConstant.PROJECT_COMMON_NAME);
        claims.put(Claims.ISSUED_AT, new Date());
        return Jwts.builder()
                .setId(CommonUtil.getUuid())
                .setClaims(claims)
                .setExpiration(generateExpirationDate())
                .signWith(SignatureAlgorithm.HS256, secret)
                .compact();
    }


    /**
     * 从token中获取JWT中的负载
     *
     * @param token token
     * @return map
     */
    public static Claims parseToken(String token) {
        try {
            return Jwts.parser()
                    .setSigningKey(generateSigningKey())
                    .parseClaimsJws(token)
                    .getBody();
        } catch (Exception ex) {
            log.info("jwt error:{}", token);
            return null;
        }
    }

    /**
     * 验证jwt是否合法
     *
     * @param token       token口令
     * @param subject     用户详情
     * @return {@link Boolean}
     */
    public static Boolean validateToken(String token, String subject) {
        String userId = getUsernameFromToken(token);
        return (userId.equals(subject)) && !isTokenExpired(token);
    }

    /**
     * token是否过期
     *
     * @param  token token口令
     * @return true：过期
     */
    public static boolean isTokenExpired(String token) {
        Date expiration = getExpirationFromToken(token);
        return expiration.before(new Date());
    }


    /**
     * 从Token中获取用户名
     *
     * @param token token口令
     * @return 用户名
     */
    public static String getUsernameFromToken(String token) {
        return getClaimFromToken(token, Claims::getSubject);
    }

    /**
     * 从Token中获取过期时间
     *
     * @param token token
     * @return 过期时间
     */
    public static Date getExpirationFromToken(String token) {
        return getClaimFromToken(token, Claims::getExpiration);
    }

    /**
     * token续期
     *
     * @return 生成过期日期
     */
    private static Date generateExpirationDate() {
        return new Date(System.currentTimeMillis() + expiration * 1000);
    }


    /**
     * 分解Token，获取需要的部分
     */
    private static <T> T getClaimFromToken(String token, Function<Claims, T> claimsResolver) {

        Claims claims = Jwts.parser()
                .setSigningKey(secret)
                .parseClaimsJws(token)
                .getBody();
        return claimsResolver.apply(claims);
    }

    private static SecretKey generateSigningKey() {
        byte[] encode = Base64.getEncoder().encode(secret.getBytes(StandardCharsets.UTF_8));
        return new SecretKeySpec(encode, 0, encode.length, "AES");
    }
}
