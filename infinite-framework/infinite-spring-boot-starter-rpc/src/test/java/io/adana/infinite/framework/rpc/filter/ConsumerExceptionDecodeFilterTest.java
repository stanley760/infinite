package io.adana.infinite.framework.rpc.filter;

import static org.assertj.core.api.Assertions.assertThat;

import io.adana.infinite.framework.common.exception.ServerException;
import org.apache.dubbo.common.URL;
import org.apache.dubbo.rpc.AppResponse;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.Result;
import org.apache.dubbo.rpc.RpcException;
import org.apache.dubbo.rpc.RpcInvocation;
import org.junit.jupiter.api.Test;

/**
 * {@link ConsumerExceptionDecodeFilter} 的解码契约测试。
 *
 * <p>契约：结果异常为 RpcException（异常反序列化退化的标志）且响应 attachments 携带 x-exception-code 时， 还原为 {@link
 * ServerException}(code, msg)；类型化业务异常与无 code 的异常原样透传。
 *
 * @author stanley
 */
class ConsumerExceptionDecodeFilterTest {

    private final ConsumerExceptionDecodeFilter filter = new ConsumerExceptionDecodeFilter();

    @Test
    void restoresServerExceptionFromAttachmentsWhenResultHasRpcException() {
        RpcException degraded =
                new RpcException(RpcException.SERIALIZATION_EXCEPTION, "decode failed");
        AppResponse result = new AppResponse(degraded);
        result.setAttachment(ProviderExceptionFilter.ATTACHMENT_EXCEPTION_CODE, "401");
        result.setAttachment(ProviderExceptionFilter.ATTACHMENT_EXCEPTION_MSG, "token expired");

        filter.onResponse(result, new StubInvoker(), new RpcInvocation());

        assertThat(result.getException()).isInstanceOf(ServerException.class);
        ServerException restored = (ServerException) result.getException();
        assertThat(restored.getCode()).isEqualTo(401);
        assertThat(restored.getMsg()).isEqualTo("token expired");
    }

    @Test
    void keepsTypedServerExceptionUntouched() {
        ServerException typed = new ServerException("token expired", 401);
        AppResponse result = new AppResponse(typed);
        result.setAttachment(ProviderExceptionFilter.ATTACHMENT_EXCEPTION_CODE, "401");
        result.setAttachment(ProviderExceptionFilter.ATTACHMENT_EXCEPTION_MSG, "token expired");

        filter.onResponse(result, new StubInvoker(), new RpcInvocation());

        // 主通道保真：已是类型化业务异常，无需解码
        assertThat(result.getException()).isSameAs(typed);
    }

    @Test
    void keepsResultWithoutExceptionUntouched() {
        AppResponse result = new AppResponse((Object) "ok");
        result.setAttachment(ProviderExceptionFilter.ATTACHMENT_EXCEPTION_CODE, "401");

        filter.onResponse(result, new StubInvoker(), new RpcInvocation());

        assertThat(result.hasException()).isFalse();
        assertThat(result.getValue()).isEqualTo("ok");
    }

    @Test
    void keepsRpcExceptionWithoutCodeAttachmentUntouched() {
        RpcException rpcException = new RpcException(RpcException.TIMEOUT_EXCEPTION, "timeout");
        AppResponse result = new AppResponse(rpcException);
        result.setAttachment(ProviderExceptionFilter.ATTACHMENT_EXCEPTION_MSG, "token expired");

        filter.onResponse(result, new StubInvoker(), new RpcInvocation());

        // 无 code 标记：无法判定为业务异常，保持原样（如超时等框架异常）
        assertThat(result.getException()).isSameAs(rpcException);
    }

    @Test
    void keepsRpcExceptionWithMalformedCodeAttachmentUntouched() {
        RpcException rpcException = new RpcException(RpcException.BIZ_EXCEPTION, "remote error");
        AppResponse result = new AppResponse(rpcException);
        result.setAttachment(ProviderExceptionFilter.ATTACHMENT_EXCEPTION_CODE, "not-a-number");

        filter.onResponse(result, new StubInvoker(), new RpcInvocation());

        assertThat(result.getException()).isSameAs(rpcException);
    }

    @Test
    void keepsOtherRuntimeExceptionWithCodeAttachmentUntouched() {
        // 非 RpcException 的类型化异常（已成功反序列化）：保留原类型，不用 attachments 覆盖
        IllegalStateException typed = new IllegalStateException("conflict");
        AppResponse result = new AppResponse(typed);
        result.setAttachment(ProviderExceptionFilter.ATTACHMENT_EXCEPTION_CODE, "409");

        filter.onResponse(result, new StubInvoker(), new RpcInvocation());

        assertThat(result.getException()).isSameAs(typed);
    }

    /** 直接返回成功响应的 Invoker 桩 */
    private static final class StubInvoker implements Invoker<Object> {
        @Override
        public Class<Object> getInterface() {
            return Object.class;
        }

        @Override
        public URL getUrl() {
            return null;
        }

        @Override
        public boolean isAvailable() {
            return true;
        }

        @Override
        public void destroy() {
            // no-op
        }

        @Override
        public Result invoke(Invocation invocation) {
            return new AppResponse((Object) null);
        }
    }
}
