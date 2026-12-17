package io.adana.infinite.system.application.command.cache;

import io.adana.infinite.system.infrastructure.mapper.CacheInstanceMapper;
import io.adana.infinite.system.infrastructure.mapper.CacheStatMapper;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * 缓存监控维护任务：统计保留 7 天；心跳超时 15 分钟的实例标记离线。
 *
 * @author stanley
 */
@Slf4j
@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class CacheStatCleanupTask {

    private static final int STAT_RETAIN_DAYS = 7;
    private static final int OFFLINE_THRESHOLD_MINUTES = 15;

    private final CacheStatMapper statMapper;
    private final CacheInstanceMapper instanceMapper;

    /** 每天 03:30 清理过期统计 */
    @Scheduled(cron = "0 30 3 * * ?")
    public void cleanupStats() {
        try {
            int deleted = statMapper.deleteBefore(LocalDateTime.now().minusDays(STAT_RETAIN_DAYS));
            log.info(
                    "[cache-monitor] cleaned {} stat rows older than {} days",
                    deleted,
                    STAT_RETAIN_DAYS);
        } catch (Exception e) {
            log.error("[cache-monitor] cleanup stats fail", e);
        }
    }

    /** 每 5 分钟标记心跳超时的实例为离线 */
    @Scheduled(fixedDelay = 300_000, initialDelay = 60_000)
    public void markOfflineInstances() {
        try {
            int marked =
                    instanceMapper.markOfflineBefore(
                            LocalDateTime.now().minusMinutes(OFFLINE_THRESHOLD_MINUTES));
            if (marked > 0) {
                log.info("[cache-monitor] marked {} instances offline", marked);
            }
        } catch (Exception e) {
            log.error("[cache-monitor] mark offline fail", e);
        }
    }
}
