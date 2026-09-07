package io.adana.infinite.infrabase.biz.infrastructure.config;

import java.util.HashMap;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 短信配置（前缀 infinite.sms）
 *
 * <p>provider 为主开关：{@code mock}（默认，不发真实短信）/ {@code aliyun} / {@code tencent}。 真实 provider 需配置凭据与
 * scene→模板映射（国内短信服务要求每个场景单独审核模板），缺失时启动快速失败。 凭据经 KMS/环境变量注入，不进 git。
 *
 * <p>示例（tencent）: secret-id/secret-key 经环境变量注入，templates 为 scene→模板ID 映射， key 对应
 * SmsSceneEnum#getScene()（1=管理员登录, 2=管理员重置密码）。
 *
 * @author stanley
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "infinite.sms")
public class SmsProperties {

    /** 短信提供者：mock / aliyun / tencent */
    private String provider = "mock";

    /**
     * 是否跳过真实发送（兼容旧配置）
     *
     * @deprecated 语义已由 {@link #provider} 统一（provider=mock 即不真实发送）；显式配置为 true 时即使 provider
     *     为真实厂商也跳过发送（安全兜底）
     */
    @Deprecated private boolean mock = true;

    private final Aliyun aliyun = new Aliyun();

    private final Tencent tencent = new Tencent();

    /** 是否处于 mock 模式（不发送真实短信） */
    public boolean isMockMode() {
        return mock || "mock".equalsIgnoreCase(provider);
    }

    /** 阿里云短信配置 */
    @Getter
    @Setter
    public static class Aliyun {

        /** AccessKey ID（KMS/环境变量注入） */
        private String accessKeyId;

        /** AccessKey Secret */
        private String accessKeySecret;

        /** 短信签名（需与控制台备案一致） */
        private String signName;

        /** scene → 模板 Code（key 为 {@code SmsSceneEnum#getScene()}） */
        private Map<Integer, String> templates = new HashMap<>();
    }

    /** 腾讯云短信配置 */
    @Getter
    @Setter
    public static class Tencent {

        /** SecretId（KMS/环境变量注入） */
        private String secretId;

        /** SecretKey */
        private String secretKey;

        /** 短信应用 SDK AppId */
        private String sdkAppId;

        /** 短信签名 */
        private String signName;

        /** 地域（默认广州） */
        private String region = "ap-guangzhou";

        /** scene → 模板 ID（key 为 {@code SmsSceneEnum#getScene()}） */
        private Map<Integer, String> templates = new HashMap<>();
    }
}
