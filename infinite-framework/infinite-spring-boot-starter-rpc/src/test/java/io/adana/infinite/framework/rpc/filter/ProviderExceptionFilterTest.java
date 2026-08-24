package io.adana.infinite.framework.rpc.filter;

import static org.assertj.core.api.Assertions.assertThat;

import io.adana.infinite.framework.common.exception.ServerException;
import org.apache.dubbo.common.URL;
import org.apache.dubbo.rpc.AppResponse;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.Result;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.RpcException;
import org.apache.dubbo.rpc.RpcInvocation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * {@link ProviderExceptionFilter} 的异常契约测试。
 *
 * <p>契约：业务异常（{@link ServerException}）的类型化实例作为主通道原样传递（不包装）， 同时将 code/msg 写入响应 Result attachments
 * 作为降级通道，供 Consumer 端 exceptionDecodeConsumerFilter 在 异常反序列化退化 (RpcException) 时还原业务异常。
 *
 * @author stanley
 */
class ProviderExceptionFilterTest {

    private final ProviderExceptionFilter filter = new ProviderExceptionFilter();

    @AfterEach
    void cleanServerContext() {
        RpcContext.getServerContext().clearAttachments();
    }

    @Test
    void writesCodeAndMsgToResultAttachmentsForServerException() {
        AppResponse result = new AppResponse(new ServerException("token expired", 401));

        filter.onResponse(result, new StubInvoker(), new RpcInvocation());

        assertThat(result.getAttachment(ProviderExceptionFilter.ATTACHMENT_EXCEPTION_CODE))
                .isEqualTo("401");
        assertThat(result.getAttachment(ProviderExceptionFilter.ATTACHMENT_EXCEPTION_MSG))
                .isEqualTo("token expired");
    }

    @Test
    void writesMsgOnlyToResultAttachmentsForUnknownException() {
        AppResponse result = new AppResponse(new IllegalStateException("boom"));

        filter.onResponse(result, new StubInvoker(), new RpcInvocation());

        assertThat(result.getAttachment(ProviderExceptionFilter.ATTACHMENT_EXCEPTION_CODE))
                .isNull();
        assertThat(result.getAttachment(ProviderExceptionFilter.ATTACHMENT_EXCEPTION_MSG))
                .isEqualTo("boom");
    }

    @Test
    void keepsTypedServerExceptionUnwrappedAsPrimaryChannel() {
        ServerException original = new ServerException("token expired", 401);
        AppResponse result = new AppResponse(original);

        filter.onResponse(result, new StubInvoker(), new RpcInvocation());

        // 主通道保真：类型化异常原样传递，不包装为 RpcException
        assertThat(result.getException()).isSameAs(original);
    }

    @Test
    void passesRpcExceptionThroughWithoutExceptionAttachments() {
        RpcException rpcException = new RpcException(RpcException.BIZ_EXCEPTION, "remote error");
        AppResponse result = new AppResponse(rpcException);

        filter.onResponse(result, new StubInvoker(), new RpcInvocation());

        assertThat(result.getException()).isSameAs(rpcException);
        assertThat(result.getAttachment(ProviderExceptionFilter.ATTACHMENT_EXCEPTION_MSG)).isNull();
    }

    @Test
    void fallsBackToClassNameWhenExceptionHasNoMessage() {
        AppResponse result = new AppResponse(new IllegalStateException());

        filter.onResponse(result, new StubInvoker(), new RpcInvocation());

        assertThat(result.getAttachment(ProviderExceptionFilter.ATTACHMENT_EXCEPTION_MSG))
                .isEqualTo(IllegalStateException.class.getName());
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
