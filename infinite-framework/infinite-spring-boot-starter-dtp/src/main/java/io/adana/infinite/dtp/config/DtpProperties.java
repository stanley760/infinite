package io.adana.infinite.dtp.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * 动态线程池全局配置，对应 {@code dtp} 前缀。
 * <p>
 * 示例：
 * <pre>
 * dtp:
 *   enabled: true
 *   enabled-collect: true
 *   monitor-interval: 5
 *   platforms:
 *     - platform: ding
 *       webhook: https://oapi.dingtalk.com/robot/send?access_token=xxx
 *   executors:
 *     - thread-pool-name: orderExecutor
 *       core-pool-size: 2
 *       maximum-pool-size: 8
 * </pre>
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Data
@ConfigurationProperties(prefix = "dtp")
public class DtpProperties {

    /**
     * 是否启用 dtp starter。
     */
    private boolean enabled = true;

    /**
     * 是否打印启动 banner。
     */
    private boolean enabledBanner = true;

    /**
     * 是否启用指标采集。
     */
    private boolean enabledCollect = true;

    /**
     * 监控采集周期（秒）。
     */
    private int monitorInterval = 5;

    /**
     * 采集器类型：micrometer / logging。
     */
    private List<String> collectorTypes;

    /**
     * 指标日志输出路径。
     */
    private String logPath;

    /**
     * 报警平台列表。
     */
    private List<NotifyPlatform> platforms;

    /**
     * 全局默认线程池配置，executors 中未显式指定的字段会回退到此。
     */
    private DtpExecutorProps globalExecutorProps;

    /**
     * 自建动态线程池配置列表。
     */
    private List<DtpExecutorProps> executors;

    /**
     * Tomcat 内部线程池纳管配置（后续适配器步骤使用）。
     */
    private DtpExecutorProps tomcatTp;

    /**
     * Dubbo 内部线程池纳管配置（后续适配器步骤使用）。
     */
    private DtpExecutorProps dubboTp;

    /**
     * RocketMQ 消费线程池纳管配置（后续适配器步骤使用）。
     */
    private DtpExecutorProps rocketMqTp;
}
