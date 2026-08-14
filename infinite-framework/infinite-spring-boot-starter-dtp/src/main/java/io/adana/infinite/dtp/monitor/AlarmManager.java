package io.adana.infinite.dtp.monitor;

import io.adana.infinite.dtp.config.DtpProperties;
import io.adana.infinite.dtp.config.NotifyPlatform;
import io.adana.infinite.dtp.notifier.AlarmMessage;
import io.adana.infinite.dtp.notifier.Notifier;
import io.adana.infinite.dtp.notifier.NotifierFactory;
import io.adana.infinite.dtp.notifier.NotifyItem;
import io.adana.infinite.dtp.notifier.NotifyItemEnum;
import io.adana.infinite.dtp.support.ExecutorWrapper;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;

/**
 * 告警管理器，检查各线程池的报警项阈值，处理静默期后触发通知。
 *
 * <p>每个检测周期由 {@link DtpMonitor} 调用 {@link #checkAlarm(ExecutorWrapper, ThreadPoolStats)}，
 * 命中阈值且超过静默期则推送告警，检测结束后由 {@link #resetWindow(ExecutorWrapper)} 重置窗口计数。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Slf4j
public class AlarmManager {

    private final DtpProperties dtpProperties;

    private final NotifierFactory notifierFactory;

    /** 报警上下文：tpName + notifyType -> 上次触发时间戳（毫秒） */
    private final Map<String, Long> alarmContext = new ConcurrentHashMap<>();

    /** 主机地址 */
    private final String host;

    public AlarmManager(DtpProperties dtpProperties, NotifierFactory notifierFactory) {
        this.dtpProperties = dtpProperties;
        this.notifierFactory = notifierFactory;
        this.host = resolveHost();
    }

    /**
     * 检查单个线程池的报警项。
     *
     * @param wrapper 线程池包装器
     * @param stats 指标快照
     */
    public void checkAlarm(ExecutorWrapper wrapper, ThreadPoolStats stats) {
        if (!wrapper.isNotifyEnabled() || wrapper.getNotifyItems() == null) {
            return;
        }
        for (NotifyItem item : wrapper.getNotifyItems()) {
            if (!item.isEnabled()) {
                continue;
            }
            NotifyItemEnum type = NotifyItemEnum.of(item.getType());
            if (type == null) {
                continue;
            }
            String desc = buildDesc(type, stats, item);
            if (desc != null && shouldAlarm(wrapper, item, type)) {
                triggerAlarm(wrapper, stats, item, type, desc);
            }
        }
    }

    /**
     * 重置窗口计数器，在每个检测周期结束后调用。
     *
     * @param wrapper 线程池包装器
     */
    public void resetWindow(ExecutorWrapper wrapper) {
        wrapper.getDtpStat().resetWindow();
    }

    /** 判断是否命中阈值，返回报警描述（未命中返回 null）。 */
    private String buildDesc(NotifyItemEnum type, ThreadPoolStats stats, NotifyItem item) {
        switch (type) {
            case LIVENESS:
                if (stats.getCurrentLoad() >= item.getThreshold()) {
                    return "活跃度告警，当前 "
                            + stats.getCurrentLoad()
                            + "% >= 阈值 "
                            + item.getThreshold()
                            + "%";
                }
                break;
            case CAPACITY:
                if (stats.getQueueCapacityUsage() >= item.getThreshold()) {
                    return "队列容量告警，当前 "
                            + stats.getQueueCapacityUsage()
                            + "% >= 阈值 "
                            + item.getThreshold()
                            + "%";
                }
                break;
            case REJECT:
                if (stats.getRejectCount() >= item.getCount()) {
                    return "拒绝次数告警，当前 " + stats.getRejectCount() + " >= 阈值 " + item.getCount();
                }
                break;
            case RUN_TIMEOUT:
                if (stats.getRunTimeoutCount() >= item.getCount()) {
                    return "执行超时告警，当前 " + stats.getRunTimeoutCount() + " >= 阈值 " + item.getCount();
                }
                break;
            case QUEUE_TIMEOUT:
                if (stats.getQueueTimeoutCount() >= item.getCount()) {
                    return "排队超时告警，当前 "
                            + stats.getQueueTimeoutCount()
                            + " >= 阈值 "
                            + item.getCount();
                }
                break;
            default:
                break;
        }
        return null;
    }

    /** 判断是否应触发报警：检查静默期。 */
    private boolean shouldAlarm(ExecutorWrapper wrapper, NotifyItem item, NotifyItemEnum type) {
        String key = wrapper.getThreadPoolName() + ":" + type.getValue();
        long now = System.currentTimeMillis();
        Long lastAlarm = alarmContext.get(key);
        int silencePeriod = item.getSilencePeriod() > 0 ? item.getSilencePeriod() : 120;
        return lastAlarm == null || (now - lastAlarm) >= silencePeriod * 1000L;
    }

    /** 触发报警：构建消息并推送到关联平台。 */
    private void triggerAlarm(
            ExecutorWrapper wrapper,
            ThreadPoolStats stats,
            NotifyItem item,
            NotifyItemEnum type,
            String desc) {
        String key = wrapper.getThreadPoolName() + ":" + type.getValue();
        alarmContext.put(key, System.currentTimeMillis());
        AlarmMessage message =
                AlarmMessage.builder()
                        .notifyType(type.getValue())
                        .threadPoolName(wrapper.getThreadPoolName())
                        .threadPoolAliasName(wrapper.getThreadPoolAliasName())
                        .content(desc)
                        .corePoolSize(stats.getCorePoolSize())
                        .maximumPoolSize(stats.getMaximumPoolSize())
                        .activeCount(stats.getActiveCount())
                        .queueSize(stats.getQueueSize())
                        .queueCapacity(stats.getQueueCapacity())
                        .queueCapacityUsage(stats.getQueueCapacityUsage())
                        .currentLoad(stats.getCurrentLoad())
                        .rejectCount(stats.getRejectCount())
                        .runTimeoutCount(stats.getRunTimeoutCount())
                        .queueTimeoutCount(stats.getQueueTimeoutCount())
                        .host(host)
                        .alarmTime(System.currentTimeMillis())
                        .build();
        List<NotifyPlatform> platforms = resolvePlatforms(wrapper);
        for (NotifyPlatform platform : platforms) {
            Notifier notifier = notifierFactory.getNotifier(platform);
            if (notifier != null) {
                notifier.send(platform, message);
            } else {
                log.warn("AlarmManager no notifier for platform: {}", platform.getPlatform());
            }
        }
    }

    /** 解析线程池关联的报警平台，platformIds 为空时回退到全局所有平台。 */
    private List<NotifyPlatform> resolvePlatforms(ExecutorWrapper wrapper) {
        List<NotifyPlatform> all = dtpProperties.getPlatforms();
        if (all == null || all.isEmpty()) {
            return new ArrayList<>();
        }
        if (wrapper.getPlatformIds() == null || wrapper.getPlatformIds().isEmpty()) {
            return new ArrayList<>(all);
        }
        Map<String, NotifyPlatform> idMap = new HashMap<>();
        for (NotifyPlatform p : all) {
            if (p.getPlatformId() != null) {
                idMap.put(p.getPlatformId(), p);
            }
        }
        List<NotifyPlatform> result = new ArrayList<>();
        for (String id : wrapper.getPlatformIds()) {
            NotifyPlatform p = idMap.get(id);
            if (p != null) {
                result.add(p);
            }
        }
        if (result.isEmpty()) {
            result.addAll(all);
        }
        return result;
    }

    private String resolveHost() {
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            return "unknown";
        }
    }
}
