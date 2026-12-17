package io.adana.infinite.framework.cache.admin;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 缓存管理端配置（默认全部关闭，开启后才装配任何 Bean）。
 *
 * @author stanley
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "infinite.cache.admin")
public class CacheAdminProperties {

    /** 是否启用缓存管理端（实例上报 + 节点查询导出） */
    private boolean enabled = false;

    /** 是否启用治理（P3 审批拦截）；默认关闭，开启后按 system 下发的模式/策略判定 */
    private boolean governanceEnabled = false;

    /** 心跳间隔秒 */
    private int heartbeatSeconds = 300;

    /** 统计上报队列容量（满则丢弃最旧，绝不阻塞统计线程） */
    private int reportQueueCapacity = 64;

    /** key 浏览单页上限 */
    private int keyBrowseMaxLimit = 500;

    /** 值预览最大字节数 */
    private int valuePreviewMaxBytes = 64 * 1024;
}
