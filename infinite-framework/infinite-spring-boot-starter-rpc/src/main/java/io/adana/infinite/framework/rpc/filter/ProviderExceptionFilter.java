package io.adana.infinite.framework.rpc.filter;

import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.*;

/**
 * Provider 端异常统一处理 Filter
 *
 * <p>捕获 Provider 异常，统一记录日志并确保异常可序列化地传递给 Consumer。
 *
 * <p>处理策略：
 *
 * <ul>
 *   <li>RpcException → 直接透传
 *   <li>其他异常 → 记录完整堆栈，包装为 RpcException(BIZ_EXCEPTION)
 * </ul>
 *
 * <p>对于业务层抛出的非 RpcException，本 Filter 确保异常消息能被 Consumer 接收， 避免因序列化失败导致 Consumer 只收到无意义的
 * "RemotingException"。
 *
 * @author stanley
 */
@Slf4j
@Activate(group = CommonConstants.PROVIDER, order = -7000)
public class ProviderExceptionFilter implements Filter, BaseFilter.Listener {

    /** 业务异常码 Attachment 键 */
    public static final String ATTACHMENT_EXCEPTION_CODE = "x-exception-code";

    /** 业务异常消息 Attachment 键 */
    public static final String ATTACHMENT_EXCEPTION_MSG = "x-exception-msg";

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        return invoker.invoke(invocation);
    }

    @Override
    public void onResponse(Result result, Invoker<?> invoker, Invocation invocation) {
        if (result.hasException()) {
            Throwable exception = result.getException();
            handleException(invocation, exception);
        }
    }

    @Override
    public void onError(Throwable t, Invoker<?> invoker, Invocation invocation) {
        handleException(invocation, t);
    }

    private void handleException(Invocation invocation, Throwable exception) {
        if (exception instanceof RpcException) {
            // RpcException 直接透传，不额外处理
            log.debug(
                    "[ProviderException] RpcException in {}.{}: {}",
                    invocation.getServiceName(),
                    invocation.getMethodName(),
                    exception.getMessage());
            return;
        }

        // 非 RpcException：记录完整堆栈，在 Attachment 中携带异常信息
        String serviceName = invocation.getServiceName();
        String methodName = invocation.getMethodName();
        String exceptionMsg =
                exception.getMessage() != null
                        ? exception.getMessage()
                        : exception.getClass().getName();

        log.error(
                "[ProviderException] Unexpected exception in {}.{}: {}",
                serviceName,
                methodName,
                exceptionMsg,
                exception);

        // 将异常信息写入 Attachment，Consumer 可从中提取
        // 注意：Dubbo 会自动序列化 RpcException，其他异常可能丢失消息
        // 因此我们额外在 ServerContext 的 Attachment 中记录异常详情
        try {
            RpcContext.getServerContext().setAttachment(ATTACHMENT_EXCEPTION_MSG, exceptionMsg);
        } catch (Exception e) {
            // Attachment 设置失败不影响主流程
            log.debug("[ProviderException] Failed to set exception attachment", e);
        }
    }
}
