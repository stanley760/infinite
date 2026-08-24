package io.adana.infinite.framework.rpc.filter;

import io.adana.infinite.framework.common.exception.ServerException;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.*;

/**
 * Provider 端异常统一处理 Filter
 *
 * <p>异常传播契约（与 Consumer 端 {@code ConsumerExceptionDecodeFilter} 配对）：
 *
 * <ul>
 *   <li><b>主通道</b>：业务异常（{@link ServerException} 等）的类型化实例随响应原样传递，消费方 classpath 存在异常类型时 code/msg
 *       完整保留，不做包装
 *   <li><b>降级通道</b>：code/msg 写入响应 Result attachments（{@code x-exception-code} / {@code
 *       x-exception-msg}），跨进程随响应返回；异常反序列化退化（消费方收到 RpcException）时， Consumer 端解码 Filter 依据
 *       attachments 还原为 {@link ServerException}(code, msg)
 *   <li>serverContext attachments 同步写入，兼容既有的 {@code RpcContext.getServerContext()} 读取方式
 * </ul>
 *
 * <p>处理策略：
 *
 * <ul>
 *   <li>RpcException -> 直接透传，不写异常 attachments（框架异常由框架语义表达）
 *   <li>ServerException -> 记录日志 + 写 code/msg attachments
 *   <li>其他异常 -> 记录完整堆栈 + 仅写 msg attachment（无业务错误码）
 * </ul>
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
            handleException(invocation, result, result.getException());
        }
    }

    @Override
    public void onError(Throwable t, Invoker<?> invoker, Invocation invocation) {
        // onError 无 Result 可写，仅走 serverContext 兼容通道
        handleException(invocation, null, t);
    }

    private void handleException(Invocation invocation, Result result, Throwable exception) {
        if (exception instanceof RpcException) {
            // RpcException 直接透传，不额外处理
            log.debug(
                    "[ProviderException] RpcException in {}.{}: {}",
                    invocation.getServiceName(),
                    invocation.getMethodName(),
                    exception.getMessage());
            return;
        }

        // 非 RpcException：记录完整堆栈，提取 code/msg 写入降级通道
        String serviceName = invocation.getServiceName();
        String methodName = invocation.getMethodName();

        String exceptionMsg =
                exception.getMessage() != null
                        ? exception.getMessage()
                        : exception.getClass().getName();
        String exceptionCode = null;
        if (exception instanceof ServerException serverException) {
            exceptionCode = String.valueOf(serverException.getCode());
            if (serverException.getMsg() != null) {
                exceptionMsg = serverException.getMsg();
            }
        }

        log.error(
                "[ProviderException] Unexpected exception in {}.{}: {}",
                serviceName,
                methodName,
                exceptionMsg,
                exception);

        // 主降级通道：响应 Result attachments，跨进程随响应返回
        // （onResponse 路径可写；Attachment 写入失败不影响主流程）
        if (result != null) {
            try {
                if (exceptionCode != null) {
                    result.setAttachment(ATTACHMENT_EXCEPTION_CODE, exceptionCode);
                }
                result.setAttachment(ATTACHMENT_EXCEPTION_MSG, exceptionMsg);
            } catch (Exception e) {
                log.debug("[ProviderException] Failed to set exception attachments on result", e);
            }
        }

        // 兼容通道：serverContext attachments（既有消费方从 RpcContext.getServerContext() 读取）
        try {
            if (exceptionCode != null) {
                RpcContext.getServerContext()
                        .setAttachment(ATTACHMENT_EXCEPTION_CODE, exceptionCode);
            }
            RpcContext.getServerContext().setAttachment(ATTACHMENT_EXCEPTION_MSG, exceptionMsg);
        } catch (Exception e) {
            log.debug("[ProviderException] Failed to set exception attachment", e);
        }
    }
}
