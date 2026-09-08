package io.adana.infinite.framework.common.utils.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * login-user header 的 HMAC-SHA256 签名工具（网关签名 / 下游验签共享）
 *
 * <p>背景：网关验签后通过 {@code login-user} header 向下游注入登录用户，但该 header 本身无防伪能力—— 内网直连服务端口即可伪造任意用户身份。本工具为
 * header 附加 HMAC 签名：
 *
 * <ul>
 *   <li>网关（签名方）：配置 {@code infinite.security.login-user.secret} 后，注入 login-user 时同步注入 {@code
 *       login-user-sign} 签名头
 *   <li>下游（验签方）：配置同一密钥后，信任 login-user 前必须验签；验签失败则忽略该 header， 回退 token 本地验签路径
 * </ul>
 *
 * <p>密钥建议经 Nacos 共享配置（infinite-microservice.yml）下发，网关与全部下游服务保持一致。 签名对象为 header 原始值（URL 编码后的 JSON
 * 字符串），验签必须在 URLDecoder 解码之前对原始值进行。
 *
 * @author stanley
 */
public final class LoginUserHeaderSigner {

    /** login-user 的 HMAC-SHA256 签名 header 名 */
    public static final String SIGN_HEADER = "login-user-sign";

    private static final String HMAC_SHA256 = "HmacSHA256";

    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private LoginUserHeaderSigner() {}

    /**
     * 计算 login-user header 值的 HMAC-SHA256 签名（hex 小写）
     *
     * @param loginUserHeaderValue header 原始值（URL 编码后的 JSON 字符串）
     * @param secret 共享密钥；为空返回 null（未启用签名，兼容过渡期）
     */
    public static String sign(String loginUserHeaderValue, String secret) {
        if (secret == null || secret.isEmpty()) {
            return null;
        }
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            byte[] digest = mac.doFinal(loginUserHeaderValue.getBytes(StandardCharsets.UTF_8));
            char[] out = new char[digest.length * 2];
            for (int i = 0; i < digest.length; i++) {
                int v = digest[i] & 0xFF;
                out[i * 2] = HEX[v >>> 4];
                out[i * 2 + 1] = HEX[v & 0x0F];
            }
            return new String(out);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("login-user header 签名计算失败", e);
        }
    }

    /**
     * 校验 login-user header 签名（常量时间比较，防时序攻击）
     *
     * @param loginUserHeaderValue header 原始值（URL 编码后的 JSON 字符串，解码前）
     * @param signature 签名 header（login-user-sign）的值
     * @param secret 共享密钥；为空直接返回 false（调用方决定未配置时是否走兼容逻辑）
     */
    public static boolean verify(String loginUserHeaderValue, String signature, String secret) {
        if (secret == null || secret.isEmpty() || signature == null || signature.isEmpty()) {
            return false;
        }
        String expected = sign(loginUserHeaderValue, secret);
        if (expected == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8));
    }
}
