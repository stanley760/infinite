package io.adana.infinite.dtp.util;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * 钉钉机器人加签工具，生成 timestamp + sign 拼接到 webhook URL。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public final class DingSignUtil {

    private DingSignUtil() {}

    /**
     * 生成钉钉加签后的完整 webhook URL。
     *
     * @param webhook 原始 webhook
     * @param secret 加签密钥
     * @return 拼接 timestamp 与 sign 后的 URL
     */
    public static String sign(String webhook, String secret) {
        if (secret == null || secret.isEmpty()) {
            return webhook;
        }
        try {
            long timestamp = System.currentTimeMillis();
            String stringToSign = timestamp + "\n" + secret;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] signData = mac.doFinal(stringToSign.getBytes(StandardCharsets.UTF_8));
            String sign =
                    URLEncoder.encode(
                            Base64.getEncoder().encodeToString(signData), StandardCharsets.UTF_8);
            String separator = webhook.contains("?") ? "&" : "?";
            return webhook + separator + "timestamp=" + timestamp + "&sign=" + sign;
        } catch (Exception e) {
            throw new RuntimeException("ding sign failed", e);
        }
    }
}
