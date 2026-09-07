package io.adana.infinite.infrabase.biz.domain.service.sms;

/**
 * 渠道配置值对象（凭据已解密，仅存在于内存，不落日志）
 *
 * @param provider 厂商：mock / aliyun / tencent
 * @param apiKey 阿里AK / 腾讯SecretId
 * @param apiSecret 阿里SK / 腾讯SecretKey
 * @param sdkAppId 腾讯云 SdkAppId（仅腾讯）
 * @param signName 短信签名
 * @param region 腾讯云地域（默认 ap-guangzhou）
 * @author stanley
 */
public record SmsChannelConfig(
        String provider,
        String apiKey,
        String apiSecret,
        String sdkAppId,
        String signName,
        String region) {

    public static SmsChannelConfig mock() {
        return new SmsChannelConfig("mock", "mock", "mock", null, "mock", null);
    }
}
