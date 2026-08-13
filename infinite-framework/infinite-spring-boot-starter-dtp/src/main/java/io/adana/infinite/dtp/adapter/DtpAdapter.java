package io.adana.infinite.dtp.adapter;

import io.adana.infinite.dtp.config.DtpExecutorProps;
import io.adana.infinite.dtp.support.ExecutorWrapper;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * 三方中间件线程池适配器接口。
 * <p>
 * 各中间件（Tomcat / Dubbo / RocketMQ）内部维护自己的线程池，
 * 适配器负责将其纳管到 {@link io.adana.infinite.dtp.registry.DtpRegistry}，
 * 统一监控告警，并在配置变更时刷新其参数。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public interface DtpAdapter {

    /**
     * 适配器名称（用于日志区分）。
     *
     * @return 名称
     */
    String name();

    /**
     * 获取三方中间件内部的线程池实例，包装为 ExecutorWrapper 纳管到注册中心。
     * <p>
     * 若当前环境未引入对应中间件，应返回 null。
     * </p>
     *
     * @return 包装器，不存在则 null
     */
    ExecutorWrapper getExecutorWrapper();

    /**
     * 刷新三方中间件内部线程池参数。
     * <p>
     * 由于中间件线程池不一定是标准 ThreadPoolExecutor（如 Tomcat 的 StandardThreadExecutor），
     * 各适配器需自行实现反射刷新逻辑。
     * </p>
     *
     * @param props 最新配置
     */
    void refresh(DtpExecutorProps props);
}
