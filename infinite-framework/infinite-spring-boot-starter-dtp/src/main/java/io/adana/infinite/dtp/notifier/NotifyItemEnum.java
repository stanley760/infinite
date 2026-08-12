package io.adana.infinite.dtp.notifier;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 报警类型枚举。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Getter
@AllArgsConstructor
public enum NotifyItemEnum {

    /** 参数变更通知 */
    CHANGE("change"),

    /** 线程池活跃度报警：activeCount / maximumPoolSize */
    LIVENESS("liveness"),

    /** 队列容量阈值报警 */
    CAPACITY("capacity"),

    /** 拒绝次数报警 */
    REJECT("reject"),

    /** 任务执行超时报警 */
    RUN_TIMEOUT("run_timeout"),

    /** 任务排队超时报警 */
    QUEUE_TIMEOUT("queue_timeout");

    private final String value;

    public static NotifyItemEnum of(String value) {
        if (value == null) {
            return null;
        }
        for (NotifyItemEnum item : values()) {
            if (item.value.equals(value)) {
                return item;
            }
        }
        return null;
    }
}
