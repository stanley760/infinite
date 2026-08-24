package io.adana.infinite.framework.rpc.filter;

import io.adana.infinite.framework.common.exception.ServerException;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.*;

/**
 * Consumer 端异常解码 Filter（与 Provider 端 {@link ProviderExceptionFilter} 配对）
 *
 * <p>当 Provider 业务异常在消费方反序列化退化（收到 {@link RpcException}，如异常类型不在消费方 classpath、序列化失败）时，依据响应
 * attachments 中的 {@code x-exception-code} / {@code x-exception-msg} 还原为 {@link
 * ServerException}(code, msg)，使业务错误码跨进程保持稳定。
 *
 * <p>解码规则（保守，只在明确退化时介入）：
 *
 * <ul>
 *   <li>结果异常已是 {@link ServerException}：主通道保真，不动
 *   <li>结果异常为 RpcException 且携带有效 code attachment：还原为 ServerException
 *   <li>其余情况（无异常、非 RpcException 类型化异常、无 code、code 非数字）：原样透传
 * </ul>
 *
 * @author stanley
 */
@Slf4j
@Activate(group = CommonConstants.CONSUMER, order = -8900)
public class ConsumerExceptionDecodeFilter implements Filter, BaseFilter.Listener {

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        return invoker.invoke(invocation);
    }

    @Override
    public void onResponse(Result result, Invoker<?> invoker, Invocation invocation) {
        if (!result.hasException()) {
            return;
        }
        Throwable exception = result.getException();

        // 主通道保真：已是类型化业务异常，无需解码
        if (exception instanceof ServerException) {
            return;
        }
        // 仅对反序列化退化的 RpcException 介入；其余类型化异常（已成功反序列化）保留原类型
        if (!(exception instanceof RpcException)) {
            return;
        }

        String code = result.getAttachment(ProviderExceptionFilter.ATTACHMENT_EXCEPTION_CODE);
        String msg = result.getAttachment(ProviderExceptionFilter.ATTACHMENT_EXCEPTION_MSG);
        if (code == null || code.isEmpty()) {
            return;
        }

        try {
            ServerException restored =
                    new ServerException(
                            msg != null ? msg : exception.getMessage(), Integer.parseInt(code));
            result.setException(restored);
            log.warn(
                    "[ExceptionDecode] Restored business exception from attachments: "
                            + "code={}, msg={}, service={}",
                    code,
                    msg,
                    invocation.getServiceName());
        } catch (NumberFormatException e) {
            // code 非数字：无法判定为业务异常，保持原样
            log.debug("[ExceptionDecode] Invalid exception code attachment: {}", code);
        }
    }

    @Override
    public void onError(Throwable t, Invoker<?> invoker, Invocation invocation) {
        // onError 无 Result 可解码，透传（RpcException 已由框架语义表达）
    }
}
