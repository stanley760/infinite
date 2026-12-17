package io.adana.infinite.infrabase.biz.domain.service.sms;

import io.adana.infinite.framework.cache.core.domain.enums.CacheType;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.template.QuickJavaConfig;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsChannel;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsTemplate;
import io.adana.infinite.infrabase.biz.domain.repository.SmsChannelRepository;
import io.adana.infinite.infrabase.biz.domain.repository.SmsTemplateRepository;
import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * 短信渠道/模板配置缓存（统一缓存框架 MIXED 两级缓存）
 *
 * <p>本地 Caffeine + 远程 Redis，按 key 懒加载（CacheLoader 回源 DB）。管理端 CRUD 后调用 {@link #evictChannel} /
 * {@link #evictTemplate} 精确失效：框架经 Redis Pub/Sub 广播（syncLocal），所有节点本地缓存即时作废。
 *
 * <p>一致性兜底：本地 TTL 60s —— 广播丢失（节点重启/网络抖动）时脏窗口不超过 60s；远程 TTL 30min 兜底回源。 缓存 null 值防穿透；新建渠道/模板在 save
 * 后精确失效对应 key，不会被 null 缓存挡住。
 *
 * <p>Sender 侧无需额外失效：{@link SmsSenderFactory} 按配置指纹自愈，渠道配置刷新后自动重建。
 *
 * @author stanley
 */
@Component
@SuppressWarnings("rawtypes")
public class SmsConfigCache {

    /** 远程缓存 TTL（写路径精确失效，TTL 仅兜底） */
    private static final Duration REMOTE_EXPIRE = Duration.ofMinutes(30);

    /** 本地缓存 TTL：广播丢失时的脏窗口上限 */
    private static final Duration LOCAL_EXPIRE = Duration.ofSeconds(60);

    private final SmsChannelRepository smsChannelRepository;
    private final SmsTemplateRepository smsTemplateRepository;
    private final CacheManager cacheManager;

    private Cache<Object, Object> channelCache;
    private Cache<Object, Object> templateCache;

    public SmsConfigCache(
            SmsChannelRepository smsChannelRepository,
            SmsTemplateRepository smsTemplateRepository,
            CacheManager cacheManager) {
        this.smsChannelRepository = smsChannelRepository;
        this.smsTemplateRepository = smsTemplateRepository;
        this.cacheManager = cacheManager;
    }

    /** 启动即注册缓存实例：广播接收端按 group+name 查找实例，必须先于失效消息存在 */
    @PostConstruct
    @SuppressWarnings("unchecked")
    void initCaches() {
        channelCache =
                cacheManager.getOrCreateCache(
                        QuickJavaConfig.newBuilder("smsChannel:")
                                .cacheType(CacheType.MIXED)
                                .expire(REMOTE_EXPIRE)
                                .localExpire(LOCAL_EXPIRE)
                                .localLimit(200)
                                .syncLocal(true)
                                .cacheNullValue(true)
                                .loader(
                                        key ->
                                                smsChannelRepository
                                                        .findById((Long) key)
                                                        .orElse(null))
                                .build());
        templateCache =
                cacheManager.getOrCreateCache(
                        QuickJavaConfig.newBuilder("smsTemplate:")
                                .cacheType(CacheType.MIXED)
                                .expire(REMOTE_EXPIRE)
                                .localExpire(LOCAL_EXPIRE)
                                .localLimit(500)
                                .syncLocal(true)
                                .cacheNullValue(true)
                                .loader(
                                        key ->
                                                smsTemplateRepository
                                                        .findByCode((String) key)
                                                        .orElse(null))
                                .build());
    }

    public Optional<SmsTemplate> getTemplate(String code) {
        return Optional.ofNullable((SmsTemplate) templateCache.get(code));
    }

    public Optional<SmsChannel> getChannel(Long id) {
        return Optional.ofNullable((SmsChannel) channelCache.get(id));
    }

    /** 渠道变更/删除后调用：失效本地+远程缓存，并广播其他节点本地缓存失效 */
    public void evictChannel(Long id) {
        if (id != null) {
            channelCache.evict(id);
        }
    }

    /** 模板变更/删除后调用：失效本地+远程缓存，并广播其他节点本地缓存失效 */
    public void evictTemplate(String code) {
        if (code != null) {
            templateCache.evict(code);
        }
    }
}
