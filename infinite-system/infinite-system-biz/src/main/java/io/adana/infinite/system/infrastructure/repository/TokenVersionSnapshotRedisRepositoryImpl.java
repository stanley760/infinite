package io.adana.infinite.system.infrastructure.repository;

import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import io.adana.infinite.framework.common.utils.jwt.JwtTokenConstants;
import io.adana.infinite.framework.common.utils.jwt.TokenVersionSnapshotDTO;
import io.adana.infinite.system.domain.repository.TokenVersionSnapshotRepository;
import java.time.Duration;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

/**
 * 令牌版本快照仓储实现（Redis String：token:ver:{userId}:{userType} → JSON）
 *
 * <p>TTL 取 30 天（超过最长客户端 access TTL，且每次签发/刷新/吊销都会重写续期）。 Redis 异常时记日志不抛出： 写入失败仅退化为校验方
 * fail-open（仅验签），读取失败返回 empty。
 *
 * @author stanley
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class TokenVersionSnapshotRedisRepositoryImpl implements TokenVersionSnapshotRepository {

    /** 快照 TTL：覆盖最长 access token 生命周期，过期未续期即无必要保留 */
    private static final Duration TTL = Duration.ofDays(30);

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public void save(Long userId, Integer userType, TokenVersionSnapshotDTO snapshot) {
        try {
            String json = JacksonUtil.toJsonString(snapshot);
            stringRedisTemplate
                    .opsForValue()
                    .set(JwtTokenConstants.tokenVerRedisKey(userId, userType), json, TTL);
        } catch (Exception e) {
            log.warn(
                    "[save] 写入令牌版本快照失败, userId={}, userType={}, 原因({})",
                    userId,
                    userType,
                    e.getMessage());
        }
    }

    @Override
    public Optional<TokenVersionSnapshotDTO> find(Long userId, Integer userType) {
        try {
            String json =
                    stringRedisTemplate
                            .opsForValue()
                            .get(JwtTokenConstants.tokenVerRedisKey(userId, userType));
            return Optional.ofNullable(json).map(this::parse);
        } catch (Exception e) {
            log.warn(
                    "[find] 读取令牌版本快照失败, userId={}, userType={}, 原因({})",
                    userId,
                    userType,
                    e.getMessage());
            return Optional.empty();
        }
    }

    private TokenVersionSnapshotDTO parse(String json) {
        try {
            return JacksonUtil.parseToObject(json, TokenVersionSnapshotDTO.class);
        } catch (Exception e) {
            log.warn("[parse] 解析令牌版本快照失败, 原因({})", e.getMessage());
            return null;
        }
    }
}
