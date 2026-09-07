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
 * StringEncryptor} 解密；未配置 jasypt.encryptor.password 时 ENC() 密文会抛出明确错误（明文直通，便于开发）。 渠道配置变更后由管理端调用
 * {@link #evict} 失效缓存（Redis 广播多节点同步）。
 *
 * @author stanley
 */
@Slf4j
@Component
public class SmsSenderFactory {

    private static final String ENC_PREFIX = "ENC(";
    private static final String ENC_SUFFIX = ")";

    private final ObjectProvider<StringEncryptor> encryptorProvider;

    /** 渠道ID → Sender（含底层 SDK Client） */
    private final Map<Long, SmsSender> senderCache = new ConcurrentHashMap<>();

    public SmsSenderFactory(ObjectProvider<StringEncryptor> encryptorProvider) {
        this.encryptorProvider = encryptorProvider;
    }

    /** 按渠道取 Sender（缓存；渠道配置变更需先 evict） */
    public SmsSender getSender(SmsChannel channel) {
        return senderCache.computeIfAbsent(channel.getId(), id -> build(channel));
    }

    /** 失效指定渠道缓存（渠道变更/删除时调用） */
    public void evict(Long channelId) {
        if (channelId != null) {
            senderCache.remove(channelId);
        }
    }

    /** 失效全部缓存（模板变更不影响 Sender，仅渠道变更需要） */
    public void evictAll() {
        senderCache.clear();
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
}
