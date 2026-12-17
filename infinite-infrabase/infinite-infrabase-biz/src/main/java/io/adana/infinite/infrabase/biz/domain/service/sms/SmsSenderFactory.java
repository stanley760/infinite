package io.adana.infinite.infrabase.biz.domain.service.sms;

import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsChannel;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.jasypt.encryption.StringEncryptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * 短信发送者工厂
 *
 * <p>按渠道行实例化 Sender 并缓存（底层 SDK Client 线程安全可复用）。凭据为 {@code ENC(...)} 密文时经 Jasypt {@link
 * StringEncryptor} 解密；未配置 jasypt.encryptor.password 时 ENC() 密文会抛出明确错误（明文直通，便于开发）。
 *
 * <p>缓存自愈：缓存项记录构建时的配置指纹（provider/凭据/SdkAppId/签名），{@link #getSender} 发现指纹与当前渠道配置不一致时自动重建。
 * 因此渠道配置变更后无需显式失效广播——只要渠道缓存（{@link SmsConfigCache}）刷新出新配置，Sender 即随之重建； 广播丢失也不会导致 Sender
 * 永久持有旧凭据。Sender 为含 SDK Client 的活对象，不可序列化，故只能留在本地，不进远程缓存。
 *
 * @author stanley
 */
@Slf4j
@Component
public class SmsSenderFactory {

    private static final String ENC_PREFIX = "ENC(";
    private static final String ENC_SUFFIX = ")";

    /** 指纹字段分隔符：NUL 不会出现在任何配置字段值中，保证指纹无歧义 */
    private static final String FIELD_SEP = String.valueOf((char) 0);

    private final ObjectProvider<StringEncryptor> encryptorProvider;

    /** 渠道ID → (配置指纹, Sender)。指纹不一致即重建，避免旧凭据构建的 Client 被永久复用 */
    private final Map<Long, CachedSender> senderCache = new ConcurrentHashMap<>();

    public SmsSenderFactory(ObjectProvider<StringEncryptor> encryptorProvider) {
        this.encryptorProvider = encryptorProvider;
    }

    /** 按渠道取 Sender（配置变更时自动重建，无需显式失效） */
    public SmsSender getSender(SmsChannel channel) {
        String fingerprint = fingerprint(channel);
        return senderCache
                .compute(
                        channel.getId(),
                        (id, cached) ->
                                cached != null && cached.fingerprint().equals(fingerprint)
                                        ? cached
                                        : new CachedSender(fingerprint, build(channel)))
                .sender();
    }

    /** 构建 Sender 所用的全部配置字段（与 {@link #build} 的输入保持一致） */
    private static String fingerprint(SmsChannel channel) {
        return String.join(
                FIELD_SEP,
                String.valueOf(channel.getProvider()),
                String.valueOf(channel.getApiKey()),
                String.valueOf(channel.getApiSecret()),
                String.valueOf(channel.getSdkAppId()),
                String.valueOf(channel.getSignName()));
    }

    private SmsSender build(SmsChannel channel) {
        SmsChannelConfig config =
                new SmsChannelConfig(
                        channel.getProvider(),
                        decrypt(channel.getApiKey()),
                        decrypt(channel.getApiSecret()),
                        channel.getSdkAppId(),
                        channel.getSignName(),
                        "ap-guangzhou");
        return switch (channel.getProvider()) {
            case "mock" -> new MockSmsSender();
            case "aliyun" -> new AliyunSmsSender(config);
            case "tencent" -> new TencentSmsSender(config);
            default ->
                    throw new IllegalStateException(
                            "未知短信厂商: " + channel.getProvider() + "（支持 mock/aliyun/tencent）");
        };
    }

    /** ENC(...) 密文解密；明文直通（开发环境） */
    private String decrypt(String value) {
        if (value == null || !value.startsWith(ENC_PREFIX) || !value.endsWith(ENC_SUFFIX)) {
            return value;
        }
        StringEncryptor encryptor = encryptorProvider.getIfAvailable();
        if (encryptor == null) {
            throw new IllegalStateException(
                    "短信渠道凭据为 ENC() 密文，但未配置 jasypt.encryptor.password（StringEncryptor 不可用）");
        }
        return encryptor.decrypt(
                value.substring(ENC_PREFIX.length(), value.length() - ENC_SUFFIX.length()));
    }

    /** 缓存项：构建时的配置指纹 + Sender 实例 */
    private record CachedSender(String fingerprint, SmsSender sender) {}
}
