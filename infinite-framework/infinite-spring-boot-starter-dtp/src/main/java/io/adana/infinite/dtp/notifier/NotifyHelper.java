package io.adana.infinite.dtp.notifier;

import io.adana.infinite.dtp.executor.DtpExecutor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 通知辅助类，为线程池初始化默认报警项（当用户未配置时）。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public final class NotifyHelper {

    private NotifyHelper() {}

    /**
     * 初始化线程池的通知配置：未配置报警项时填充默认项（活跃度/队列容量/拒绝）。
     *
     * @param executor 动态线程池
     */
    public static void initNotify(DtpExecutor executor) {
        if (executor.getNotifyItems() == null || executor.getNotifyItems().isEmpty()) {
            executor.setNotifyItems(defaultNotifyItems());
        }
    }

    /**
     * 默认报警项：活跃度 70%、队列容量 70%、拒绝次数 1 次。
     *
     * @return 默认报警项列表
     */
    public static List<NotifyItem> defaultNotifyItems() {
        List<NotifyItem> items = new ArrayList<>();
        for (NotifyItemEnum type :
                Arrays.asList(
                        NotifyItemEnum.LIVENESS, NotifyItemEnum.CAPACITY, NotifyItemEnum.REJECT)) {
            NotifyItem item = new NotifyItem();
            item.setEnabled(true);
            item.setType(type.getValue());
            if (type == NotifyItemEnum.REJECT) {
                item.setCount(1);
                item.setThreshold(0);
            } else {
                item.setThreshold(70);
                item.setCount(0);
            }
            item.setPeriod(120);
            item.setSilencePeriod(120);
            items.add(item);
        }
        return items;
    }
}
