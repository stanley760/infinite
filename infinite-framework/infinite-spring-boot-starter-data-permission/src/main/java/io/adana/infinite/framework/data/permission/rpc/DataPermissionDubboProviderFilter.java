package io.adana.infinite.framework.data.permission.rpc;

import io.adana.infinite.framework.data.permission.context.DataPermissionContextHolder;
import io.adana.infinite.framework.rpc.filter.ContextPropagationConsumerFilter;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.*;

/**
 * Dubbo Provider 侧数据权限过滤器
 *
 * <p>当其他微服务通过 Dubbo RPC 调用本服务时，Consumer 侧的 {@link ContextPropagationConsumerFilter} 会将数据权限禁用标记写入
 * RPC Attachment 传递过来。本过滤器在 Provider 侧激活，负责：
 *
 * <ol>
 *   <li>从 Invocation Attachment 中读取 {@code data-permission-disable} 标记
 *   <li>若标记为 true，则通过 {@link DataPermissionContextHolder#setDisabled(boolean)} 禁用当前线程的数据权限
 *   <li>在 RPC 调用完成后（无论成功或异常），清理 ThreadLocal 上下文，防止内存泄漏
 * </ol>
 *
 * <p>激活条件：Dubbo Provider 侧自动激活（group = PROVIDER, order = -9200）
 *
 * @author ss
 * @see ContextPropagationConsumerFilter Consumer 侧对应的上下文传播过滤器
 * @see DataPermissionContextHolder 数据权限上下文持有者
 */
@Slf4j
@Activate(group = CommonConstants.PROVIDER, order = -9200)
public class DataPermissionDubboProviderFilter implements Filter, BaseFilter.Listener {

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        String dataPermissionDisable =
                invocation.getAttachment(
                        ContextPropagationConsumerFilter.ATTACHMENT_DATA_PERMISSION_DISABLE);
        if (Boolean.TRUE.toString().equals(dataPermissionDisable)) {
            log.debug(
                    "[DataPermissionDubboProviderFilter][RPC 调用 {}#{} 携带数据权限禁用标记，已禁用当前线程数据权限]",
                    invoker.getInterface().getName(),
                    invocation.getMethodName());
            DataPermissionContextHolder.setDisabled(true);
        }
        return invoker.invoke(invocation);
    }

    @Override
    public void onResponse(Result result, Invoker<?> invoker, Invocation invocation) {
        DataPermissionContextHolder.clear();
    }

    @Override
    public void onError(Throwable t, Invoker<?> invoker, Invocation invocation) {
        log.debug(
                "[DataPermissionDubboProviderFilter][RPC 调用 {}#{} 发生异常，清理数据权限上下文]",
                invoker.getInterface().getName(),
                invocation.getMethodName(),
                t);
        DataPermissionContextHolder.clear();
    }
}
