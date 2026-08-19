package io.adana.infinite.infrabase.biz.domain.service.social;

import java.time.Duration;
import lombok.RequiredArgsConstructor;
import me.zhyd.oauth.cache.AuthStateCache;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;

/**
 * JustAuth state 缓存的 Redis 实现
 *
 * <p>替代 JustAuth 默认的进程内 {@code AuthDefaultStateCache}：多实例部署下 state 的生成与校验 可能落在不同节点， 必须集中存储。TTL 10
 * 分钟（授权跳转往返窗口），到期自动失效；JustAuth {@code AuthChecker#checkState} 仅做 存在性校验（containsKey），与官方语义一致。
 *
 * @author stanley
 */
@RequiredArgsConstructor
public class RedisAuthStateCache implements AuthStateCache {

    private static final String KEY_PREFIX = "social:state:";
    private static final Duration DEFAULT_TTL = Duration.ofMinutes(10);

    private final RedissonClient redissonClient;

    @Override
    public void cache(String key, String value) {
        bucket(key).set(value, DEFAULT_TTL);
    }

    @Override
    public void cache(String key, String value, long timeout) {
        // timeout 单位毫秒（JustAuth AuthCache 约定）；非正数回退默认 TTL
        bucket(key).set(value, timeout > 0 ? Duration.ofMillis(timeout) : DEFAULT_TTL);
    }

    @Override
    public String get(String key) {
        return bucket(key).get();
    }

    @Override
    public boolean containsKey(String key) {
        return bucket(key).isExists();
    }

    private RBucket<String> bucket(String key) {
        return redissonClient.getBucket(KEY_PREFIX + key);
    }
}
