package io.adana.infinite.infrabase.biz.domain.service.sms;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsChannel;
import org.jasypt.encryption.StringEncryptor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Sender 缓存自愈回归测试。
 *
 * <p>历史 bug：evict/evictAll 全项目零调用，渠道凭据变更后所有节点的 Sender 永久持有旧凭据构建的 SDK Client。
 * 修复后按配置指纹自愈：配置变了即重建，无需失效广播。
 */
class SmsSenderFactoryTest {

    @SuppressWarnings("unchecked")
    private final ObjectProvider<StringEncryptor> encryptorProvider = mock(ObjectProvider.class);

    private final SmsSenderFactory factory = new SmsSenderFactory(encryptorProvider);

    private SmsChannel channel(long id) {
        SmsChannel channel =
                SmsChannel.create("测试渠道", "mock", "key-1", "secret-1", "sdk-app-1", "签名A", 1, null);
        channel.assignId(id);
        return channel;
    }

    @Test
    void sameConfig_returnsCachedInstance() {
        SmsChannel channel = channel(1L);
        SmsSender first = factory.getSender(channel);
        assertSame(first, factory.getSender(channel));
        // 配置相同的新聚合实例（缓存刷新后回源重建的对象）也应命中缓存
        assertSame(first, factory.getSender(channel(1L)));
    }

    @Test
    void apiKeyChange_rebuildsSender() {
        SmsChannel channel = channel(1L);
        SmsSender before = factory.getSender(channel);

        channel.setApiKey("key-2");
        assertNotSame(before, factory.getSender(channel));
    }

    @Test
    void apiSecretChange_rebuildsSender() {
        SmsChannel channel = channel(1L);
        SmsSender before = factory.getSender(channel);

        channel.setApiSecret("secret-2");
        assertNotSame(before, factory.getSender(channel));
    }

    @Test
    void signNameChange_rebuildsSender() {
        SmsChannel channel = channel(1L);
        SmsSender before = factory.getSender(channel);

        channel.setSignName("签名B");
        assertNotSame(before, factory.getSender(channel));
    }

    @Test
    void sdkAppIdChange_rebuildsSender() {
        SmsChannel channel = channel(1L);
        SmsSender before = factory.getSender(channel);

        channel.setSdkAppId("sdk-app-2");
        assertNotSame(before, factory.getSender(channel));
    }

    @Test
    void differentChannelId_isolated() {
        assertNotSame(factory.getSender(channel(1L)), factory.getSender(channel(2L)));
    }

    @Test
    void nullConfigFields_handled() {
        SmsChannel channel =
                SmsChannel.create("测试渠道", "mock", "key-1", "secret-1", null, null, 1, null);
        channel.assignId(1L);
        SmsSender first = factory.getSender(channel);
        assertSame(first, factory.getSender(channel));

        channel.setSignName("签名A");
        assertNotSame(first, factory.getSender(channel));
    }
}
