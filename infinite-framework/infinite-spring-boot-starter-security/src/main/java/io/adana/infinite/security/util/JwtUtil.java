package io.adana.infinite.security.util;

import io.adana.infinite.common.domain.consts.CommonConstant;
import io.adana.infinite.common.exception.ServerException;
import io.adana.infinite.common.utils.CommonUtil;
import io.adana.infinite.security.config.JwtProperties;
import io.adana.infinite.framework.web.utils.SpringContextUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * @author simon
 * @date 2020/8/6 14:06
 * @description jwt 生成token
 */
@Slf4j
public class JwtUtil {

    private JwtUtil() {
        throw new ServerException("can not create a instance of jwt util class.");
    }

    /**
     * 根据用户信息生成token
     *
     * @param subject user information
     * @return token
     */
    public static String generateToken(String subject, String secret, Long expiration) {

        Map<String, Object> claims = new HashMap<>(8);

        claims.put(Claims.SUBJECT, subject);
        claims.put(Claims.ISSUER, CommonConstant.PROJECT_COMMON_NAME);
        claims.put(Claims.ISSUED_AT, new Date());

        return Jwts.builder().setId(CommonUtil.getUuid()).setClaims(claims)
                .setExpiration(generateExpirationDate(expiration)).signWith(SignatureAlgorithm.HS256, secret).compact();
    }

    /**
     * 从token中获取JWT中的负载
     *
     * @param token token
     * @return map
     */
    public static Claims parseToken(String token) {

        return Jwts.parserBuilder().setSigningKey(getSigningKey()).build().parseClaimsJws(token).getBody();
    }

    /**
     * 验证jwt是否合法
     *
     * @param token   token口令
     * @param subject 用户详情
     * @return {@link Boolean}
     */
    public static Boolean validateToken(String token, String subject) {
        String userId = getUsernameFromToken(token);
        return (userId.equals(subject)) && !isTokenExpired(token);
    }

    /**
     * token是否过期
     *
     * @param token token口令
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
    private static Date generateExpirationDate(Long expiration) {
        return new Date(System.currentTimeMillis() + expiration * 1000);
    }

    /**
     * 分解Token，获取需要的部分
     */
    private static <T> T getClaimFromToken(String token, Function<Claims, T> claimsResolver) {
        JwtProperties properties = SpringContextUtil.getBean(JwtProperties.class);
        Claims claims =
                Jwts.parserBuilder().setSigningKey(properties.getSecret()).build().parseClaimsJws(token).getBody();
        return claimsResolver.apply(claims);
    }

    private static SecretKey getSigningKey() {
        JwtProperties properties = SpringContextUtil.getBean(JwtProperties.class);
        byte[] decode = Decoders.BASE64.decode(properties.getSecret());
        return Keys.hmacShaKeyFor(decode);
    }
}
