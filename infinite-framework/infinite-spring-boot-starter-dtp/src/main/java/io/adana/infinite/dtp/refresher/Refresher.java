package io.adana.infinite.dtp.refresher;

import io.adana.infinite.dtp.config.DtpProperties;

/**
 * 刷新器接口，不同配置源（Nacos / Spring Environment / Apollo ...）各自实现。
 * <p>
 * 职责：监听配置变更 → 解析为 {@link DtpProperties} → 调用注册中心实时刷新线程池参数。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public interface Refresher {

    /**
     * 启动刷新器，注册配置监听。
     */
    void start();

    /**
     * 刷新器名称（用于日志区分）。
     *
     * @return 名称
     */
    String name();
}
