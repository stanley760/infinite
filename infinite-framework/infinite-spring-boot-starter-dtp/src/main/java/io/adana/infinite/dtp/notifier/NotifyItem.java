package io.adana.infinite.dtp.notifier;

import lombok.Data;

/**
 * 报警项配置，对应一种报警类型及其阈值、静默期等参数。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Data
public class NotifyItem {

    /**
     * 是否启用该报警项。
     */
    private boolean enabled = true;

    /**
     * 报警类型，见 {@link NotifyItemEnum}。
     */
    private String type;

    /**
     * 指标检测阈值（百分比或次数，视类型而定）。
     */
    private int threshold;

    /**
     * 在一个周期窗口内，超过阈值的次数达到该值才触发报警。
     */
    private int count;

    /**
     * 检测窗口时间跨度（秒）。
     */
    private int period = 120;

    /**
     * 报警静默期（秒），触发后在 TN ~ TN+silencePeriod 内不重复报警。
     */
    private int silencePeriod = 120;

    /**
     * 集群报警触发下限。
     */
    private int clusterLimit = 1;

    /**
     * 接收人（按平台格式，如手机号逗号分隔）。
     */
    private String receivers;
}
