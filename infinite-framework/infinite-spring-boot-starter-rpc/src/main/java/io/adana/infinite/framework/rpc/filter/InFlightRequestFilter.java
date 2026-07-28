package io.adana.infinite.framework.rpc.filter;

import io.adana.infinite.framework.rpc.manager.DubboGracefulShutdownManager;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.*;

/**
 * Provider 端在途请求计数 Filter
 *
 * <p>配合 {@link DubboGracefulShutdownManager} 实现优雅停机。 在每个请求进入时递增计数器，请求结束时递减。
 *
 * <p>此 Filter 通过 Spring 注入 {@link DubboGracefulShutdownManager}， 需要在 AutoConfiguration 中设置实例。
 *
 * @author stanley
 */
@Slf4j
@Activate(
        group = CommonConstants.PROVIDER,
        order = -10000,
        value = "infinite.graceful.shutdown.enabled")
public class InFlightRequestFilter implements Filter, BaseFilter.Listener {

    /** -- SETTER -- 设置 ShutdownManager 实例（由 AutoConfiguration 调用） */
    @Setter private static volatile DubboGracefulShutdownManager shutdownManager;

    /** 清理静态引用（由 AutoConfiguration 在容器关闭时调用，防止内存泄漏） */
    public static void cleanup() {
        shutdownManager = null;
    }

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        DubboGracefulShutdownManager manager = shutdownManager;
        if (manager != null) {
            manager.onRequestStart();
        }
        return invoker.invoke(invocation);
    }

    @Override
    public void onResponse(Result result, Invoker<?> invoker, Invocation invocation) {
        DubboGracefulShutdownManager manager = shutdownManager;
        if (manager != null) {
            manager.onRequestEnd();
        }
    }

    @Override
    public void onError(Throwable t, Invoker<?> invoker, Invocation invocation) {
        DubboGracefulShutdownManager manager = shutdownManager;
        if (manager != null) {
            manager.onRequestEnd();
        }
    }
}
