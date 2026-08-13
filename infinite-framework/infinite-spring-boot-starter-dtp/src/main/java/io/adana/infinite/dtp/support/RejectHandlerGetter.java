package io.adana.infinite.dtp.support;

import io.adana.infinite.dtp.stat.DtpStat;

import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 拒绝策略获取器。
 * <p>
 * 根据名称构建 JDK 内置拒绝策略或自定义拒绝策略实例；
 * {@link #getProxy} 包装拒绝策略以支持拒绝次数统计。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public final class RejectHandlerGetter {

    private RejectHandlerGetter() {
    }

    /**
     * 根据拒绝策略名称构建实例。
     * 支持简单名（AbortPolicy 等）和全限定类名。
     *
     * @param name 拒绝策略名称
     * @return 拒绝策略实例
     */
    public static RejectedExecutionHandler buildRejectedHandler(String name) {
        if (name == null || name.isEmpty()) {
            return new ThreadPoolExecutor.AbortPolicy();
        }
        String simple = name;
        int dot = name.lastIndexOf('.');
        if (dot >= 0) {
            simple = name.substring(dot + 1);
        }
        switch (simple) {
            case "AbortPolicy":
                return new ThreadPoolExecutor.AbortPolicy();
            case "CallerRunsPolicy":
                return new ThreadPoolExecutor.CallerRunsPolicy();
            case "DiscardOldestPolicy":
                return new ThreadPoolExecutor.DiscardOldestPolicy();
            case "DiscardPolicy":
                return new ThreadPoolExecutor.DiscardPolicy();
            default:
                try {
                    Class<?> clazz = Class.forName(name);
                    return (RejectedExecutionHandler) clazz.getDeclaredConstructor().newInstance();
                } catch (Exception e) {
                    return new ThreadPoolExecutor.AbortPolicy();
                }
        }
    }

    /**
     * 包装拒绝策略以支持拒绝次数统计。
     * <p>
     * 返回 {@link RejectHandlerProxy}，在委托原始拒绝策略前累计拒绝次数到 {@link DtpStat}。
     * 替代原 AwareManager.beforeReject 的拒绝计数逻辑。
     * </p>
     *
     * @param handler 原始拒绝策略
     * @param dtpStat 统计计数器
     * @return 包装后的拒绝策略
     */
    public static RejectedExecutionHandler getProxy(RejectedExecutionHandler handler, DtpStat dtpStat) {
        if (handler instanceof RejectHandlerProxy) {
            return handler;
        }
        return new RejectHandlerProxy(handler, dtpStat);
    }
}
