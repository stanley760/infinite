package io.adana.infinite.infrabase.biz.domain.service.sms;

import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsChannel;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsTemplate;
import io.adana.infinite.infrabase.biz.domain.repository.SmsChannelRepository;
import io.adana.infinite.infrabase.biz.domain.repository.SmsTemplateRepository;
import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RTopic;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

/**
 * 短信渠道/模板配置本地缓存
 *
 * <p>TTL 60s 兜底 + Redis 广播主动失效（管理端 CRUD 后即时生效，多节点同步）。
 *
 * @author stanley
 */
@Slf4j
@Component
public class SmsConfigCache {

    /** 配置变更广播主题（管理端 CRUD 后发布） */
    public static final String INVALIDATE_TOPIC = "infinite:sms:config:invalidate";

    private static final Duration TTL = Duration.ofSeconds(60);

    private final SmsChannelRepository smsChannelRepository;
    private final SmsTemplateRepository smsTemplateRepository;
    private final RedissonClient redissonClient;

    private final Map<Long, SmsChannel> channelCache = new ConcurrentHashMap<>();
    private final Map<String, SmsTemplate> templateCache = new ConcurrentHashMap<>();
    private volatile long loadedAt = 0;

    public SmsConfigCache(
            SmsChannelRepository smsChannelRepository,
            SmsTemplateRepository smsTemplateRepository,
            RedissonClient redissonClient) {
        this.smsChannelRepository = smsChannelRepository;
        this.smsTemplateRepository = smsTemplateRepository;
        this.redissonClient = redissonClient;
    }

    /** 订阅配置变更广播：收到即清空本地缓存 */
    @PostConstruct
    void subscribeInvalidate() {
        RTopic topic = redissonClient.getTopic(INVALIDATE_TOPIC);
        topic.addListener(String.class, (channel, msg) -> invalidate());
    }

    public Optional<SmsTemplate> getTemplate(String code) {
        refreshIfStale();
        return Optional.ofNullable(templateCache.get(code));
    }

    public Optional<SmsChannel> getChannel(Long id) {
        refreshIfStale();
        return Optional.ofNullable(channelCache.get(id));
    }

    /** 管理端 CRUD 后调用：清本地缓存并广播其他节点 */
    public void invalidateAndBroadcast() {
        invalidate();
        try {
            redissonClient.getTopic(INVALIDATE_TOPIC).publish("sms-config-changed");
        } catch (Exception e) {
            log.warn("[SmsConfigCache] 配置变更广播失败（各节点将由 TTL 兜底刷新）: {}", e.getMessage());
        }
    }

    private void invalidate() {
        channelCache.clear();
        templateCache.clear();
        loadedAt = 0;
    }

    /** TTL 过期时整表重载（渠道/模板均为小表，全量加载成本可忽略） */
    private synchronized void refreshIfStale() {
        if (System.currentTimeMillis() - loadedAt < TTL.toMillis()) {
            return;
        }
        channelCache.clear();
        templateCache.clear();
        smsChannelRepository.findAll().forEach(c -> channelCache.put(c.getId(), c));
        smsTemplateRepository.findAll().forEach(t -> templateCache.put(t.getCode(), t));
        loadedAt = System.currentTimeMillis();
    }
}
