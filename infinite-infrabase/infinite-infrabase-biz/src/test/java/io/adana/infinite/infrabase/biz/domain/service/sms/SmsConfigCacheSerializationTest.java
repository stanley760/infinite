package io.adana.infinite.infrabase.biz.domain.service.sms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.adana.infinite.framework.cache.core.domain.response.CacheValueHolder;
import io.adana.infinite.framework.cache.core.support.json.Fastjson2ValueDecoder;
import io.adana.infinite.framework.cache.core.support.json.Fastjson2ValueEncoder;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsChannel;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsTemplate;
import org.junit.jupiter.api.Test;

/**
 * 短信配置聚合的远程缓存序列化回归测试。
 *
 * <p>SmsConfigCache 迁入统一缓存框架后，聚合经全局 FASTJSON2 编解码器进出 Redis。 聚合核心字段（id/name/code 等）为私有且无
 * setter，此测试确认 fastjson2 默认行为能完整往返， 否则需在 QuickJavaConfig 上显式指定 FieldBased 编解码器。
 */
class SmsConfigCacheSerializationTest {

    private final Fastjson2ValueEncoder encoder = Fastjson2ValueEncoder.INSTANCE;
    private final Fastjson2ValueDecoder decoder = Fastjson2ValueDecoder.INSTANCE;

    @Test
    void smsChannel_roundTrip_allFieldsSurvive() {
        SmsChannel channel =
                SmsChannel.create(
                        "测试渠道", "aliyun", "ENC(key)", "ENC(secret)", "sdk-app-1", "签名A", 1, "备注");
        channel.assignId(42L);

        Object decoded = decoder.apply(encoder.apply(channel));

        SmsChannel result = assertInstanceOf(SmsChannel.class, decoded);
        assertEquals(42L, result.getId());
        assertEquals("测试渠道", result.getName());
        assertEquals("aliyun", result.getProvider());
        assertEquals("ENC(key)", result.getApiKey());
        assertEquals("ENC(secret)", result.getApiSecret());
        assertEquals("sdk-app-1", result.getSdkAppId());
        assertEquals("签名A", result.getSignName());
        assertEquals(1, result.getStatus());
        assertEquals("备注", result.getRemark());
        assertTrue(result.isEnabled());
    }

    @Test
    void smsTemplate_roundTrip_allFieldsSurvive() {
        SmsTemplate template =
                SmsTemplate.create(
                        "登录验证码",
                        "admin_login_captcha",
                        42L,
                        "SMS_123456",
                        "您的验证码是{code}",
                        "[\"code\"]",
                        1,
                        "备注");
        template.assignId(7L);

        Object decoded = decoder.apply(encoder.apply(template));

        SmsTemplate result = assertInstanceOf(SmsTemplate.class, decoded);
        assertEquals(7L, result.getId());
        assertEquals("登录验证码", result.getName());
        assertEquals("admin_login_captcha", result.getCode());
        assertEquals(42L, result.getChannelId());
        assertEquals("SMS_123456", result.getProviderTemplateId());
        assertEquals("您的验证码是{code}", result.getContent());
        assertEquals("[\"code\"]", result.getParams());
        assertEquals(1, result.getStatus());
        assertEquals("备注", result.getRemark());
        assertEquals(java.util.List.of("code"), result.paramNames());
    }

    @Test
    void cacheValueHolder_roundTrip() {
        SmsChannel channel =
                SmsChannel.create("测试渠道", "mock", "key", "secret", null, "签名", 1, null);
        channel.assignId(1L);
        CacheValueHolder<SmsChannel> holder = new CacheValueHolder<>(channel, 60_000L);

        Object decoded = decoder.apply(encoder.apply(holder));

        CacheValueHolder<?> result = assertInstanceOf(CacheValueHolder.class, decoded);
        assertEquals(holder.getExpireTime(), result.getExpireTime());
        SmsChannel value = assertInstanceOf(SmsChannel.class, result.getValue());
        assertEquals(1L, value.getId());
        assertEquals("mock", value.getProvider());
    }
}
