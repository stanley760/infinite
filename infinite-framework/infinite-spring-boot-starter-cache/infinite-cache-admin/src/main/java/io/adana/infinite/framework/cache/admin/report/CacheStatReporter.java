package io.adana.infinite.framework.cache.admin.report;

import io.adana.infinite.framework.cache.admin.support.CacheInstanceIdentity;
import io.adana.infinite.framework.cache.core.metric.StatInfo;
import io.adana.infinite.framework.cache.core.support.stat.CacheStat;
import io.adana.infinite.framework.common.context.TenantContextHolder;
import io.adana.infinite.framework.common.system.cache.dto.CacheStatItemDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheStatReportDTO;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import lombok.extern.slf4j.Slf4j;

/**
 * 统计上报器：作为 {@code Consumer<StatInfo>} Bean 替换默认的 StatInfoLogger。
 *
 * <p>性能红线：accept() 只做内存入队，网络 IO 全部在独立守护线程；队列满丢弃最旧并计数告警。
 *
 * @author stanley
 */
@Slf4j
public class CacheStatReporter implements Consumer<StatInfo> {

    private final CacheAdminTransport transport;
    private final CacheInstanceIdentity identity;
    private final BlockingQueue<CacheStatReportDTO> queue;
    private final AtomicLong dropCount = new AtomicLong();

    private volatile boolean running;
    private Thread worker;

    public CacheStatReporter(
            CacheAdminTransport transport, CacheInstanceIdentity identity, int queueCapacity) {
        this.transport = transport;
        this.identity = identity;
        this.queue = new ArrayBlockingQueue<>(Math.max(8, queueCapacity));
    }

    @Override
    public void accept(StatInfo statInfo) {
        if (statInfo == null || statInfo.getStats() == null || statInfo.getStats().isEmpty()) {
            return;
        }
        CacheStatReportDTO dto = new CacheStatReportDTO();
        dto.setAppName(identity.getAppName());
        dto.setInstanceId(identity.getInstanceId());
        dto.setTenantId(TenantContextHolder.getTenantId());
        dto.setStatStartTime(statInfo.getStartTime());
        dto.setStatEndTime(statInfo.getEndTime());
        List<CacheStatItemDTO> items = new ArrayList<>();
        for (CacheStat stat : statInfo.getStats()) {
            items.add(toItem(stat));
        }
        dto.setStats(items);

        if (!queue.offer(dto)) {
            queue.poll();
            long dropped = dropCount.incrementAndGet();
            if (dropped % 100 == 1) {
                log.warn("[cache-admin] stat report queue full, total dropped={}", dropped);
            }
            queue.offer(dto);
        }
    }

    private CacheStatItemDTO toItem(CacheStat stat) {
        CacheStatItemDTO item = new CacheStatItemDTO();
        item.setGroup(stat.getGroup());
        item.setCacheName(stat.getCacheName());
        item.setGetHitCount(stat.getGetHitCount());
        item.setGetMissCount(stat.getGetMissCount());
        item.setGetExpireCount(stat.getGetExpireCount());
        item.setGetFailCount(stat.getGetFailCount());
        item.setPutSuccessCount(stat.getPutSuccessCount());
        item.setPutFailCount(stat.getPutFailCount());
        item.setRemoveSuccessCount(stat.getRemoveSuccessCount());
        item.setRemoveFailCount(stat.getRemoveFailCount());
        item.setLoadSuccessCount(stat.getLoadSuccessCount());
        item.setLoadFailCount(stat.getLoadFailCount());
        item.setAvgGetTime(stat.avgGetTime());
        item.setAvgPutTime(stat.avgPutTime());
        item.setAvgRemoveTime(stat.avgRemoveTime());
        item.setAvgLoadTime(stat.avgLoadTime());
        item.setHitRate(stat.hitRate());
        item.setQps(stat.qps());
        item.setPutTps(stat.putTps());
        return item;
    }

    public void start() {
        running = true;
        worker = new Thread(this::loop, "cache-stat-reporter");
        worker.setDaemon(true);
        worker.start();
        log.info("[cache-admin] stat reporter started, app={}", identity.getAppName());
    }

    public void stop() {
        running = false;
        if (worker != null) {
            worker.interrupt();
        }
    }

    private void loop() {
        while (running) {
            try {
                CacheStatReportDTO dto = queue.poll(1, TimeUnit.SECONDS);
                if (dto != null) {
                    transport.reportStat(dto);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Throwable e) {
                log.warn("[cache-admin] stat report loop error: {}", e.getMessage());
            }
        }
    }
}
