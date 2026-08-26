package io.adana.infinite.framework.rpc.filter;

import static org.assertj.core.api.Assertions.assertThat;

import io.adana.infinite.framework.common.context.GrayContextHolder;
import io.adana.infinite.framework.common.domain.consts.GrayConstants;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.apache.dubbo.common.URL;
import org.apache.dubbo.rpc.AppResponse;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.Result;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.model.ServiceModel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * 灰度上下文 Dubbo 透传测试。
 *
 * <p>契约：Consumer 侧把 GrayContextHolder 中的灰度 version/tag 附加到 invocation attachments； Provider
 * 侧在调用业务方法前从 attachments 恢复到 GrayContextHolder，并在 onResponse/onError 清理。
 *
 * <p>本沙箱 Mockito MockMaker 初始化失败，故用手写 Fake 替代 mock。
 *
 * @author stanley
 */
class GrayPropagationTest {

    @AfterEach
    void tearDown() {
        GrayContextHolder.clear();
        RpcContext.getServerContext().clearAttachments();
    }

    @Test
    void consumerFilter_attachesGrayContext() throws Exception {
        GrayContextHolder.setGrayVersion("v2");
        GrayContextHolder.setGrayTag("stanley");
        FakeInvocation invocation = new FakeInvocation();

        new ContextPropagationConsumerFilter().invoke(new FakeInvoker(), invocation);

        assertThat(invocation.getAttachment(GrayConstants.HEADER_GRAY_VERSION)).isEqualTo("v2");
        assertThat(invocation.getAttachment(GrayConstants.ATTACHMENT_GRAY_TAG))
                .isEqualTo("stanley");
    }

    @Test
    void providerFilter_restoresGrayContextAndClearsAfter() throws Exception {
        FakeInvocation invocation = new FakeInvocation();
        invocation.setAttachment(GrayConstants.HEADER_GRAY_VERSION, "v2");
        invocation.setAttachment(GrayConstants.ATTACHMENT_GRAY_TAG, "stanley");

        ContextPropagationProviderFilter provider = new ContextPropagationProviderFilter();
        FakeInvoker invoker = new FakeInvoker();
        Result result = provider.invoke(invoker, invocation);

        // invoke 期间 Holder 已恢复（FakeInvoker.invoke 返回前读到了版本）
        assertThat(result.getValue()).isEqualTo("v2");

        // onResponse 之后 Holder 已清理
        provider.onResponse(result, invoker, invocation);
        assertThat(GrayContextHolder.getGrayVersion()).isNull();
        assertThat(GrayContextHolder.getGrayTag()).isNull();
    }

    @Test
    void providerFilter_clearsGrayContextOnError() throws Exception {
        FakeInvocation invocation = new FakeInvocation();
        invocation.setAttachment(GrayConstants.HEADER_GRAY_VERSION, "v2");
        invocation.setAttachment(GrayConstants.ATTACHMENT_GRAY_TAG, "stanley");

        ContextPropagationProviderFilter provider = new ContextPropagationProviderFilter();
        FakeInvoker invoker = new FakeInvoker();
        Result result = provider.invoke(invoker, invocation);

        // onError 之后 Holder 已清理
        provider.onError(new IllegalStateException("boom"), invoker, invocation);
        assertThat(GrayContextHolder.getGrayVersion()).isNull();
        assertThat(GrayContextHolder.getGrayTag()).isNull();
    }

    /** 以 Map 为 attachment 存储的最小 Invocation 假实现 */
    private static final class FakeInvocation implements Invocation {

        private final Map<String, Object> attachments = new LinkedHashMap<>();

        @Override
        public String getTargetServiceUniqueName() {
            return "io.a.Api";
        }

        @Override
        public String getProtocolServiceKey() {
            return "io.a.Api";
        }

        @Override
        public String getMethodName() {
            return "echo";
        }

        @Override
        public String getServiceName() {
            return "io.a.Api";
        }

        @Override
        public Class<?>[] getParameterTypes() {
            return new Class<?>[0];
        }

        @Override
        public Object[] getArguments() {
            return new Object[0];
        }

        @Override
        public Map<String, String> getAttachments() {
            Map<String, String> stringAttachments = new HashMap<>();
            attachments.forEach(
                    (k, v) -> stringAttachments.put(k, v == null ? null : v.toString()));
            return stringAttachments;
        }

        @Override
        public Map<String, Object> getObjectAttachments() {
            return attachments;
        }

        @Override
        public Map<String, Object> copyObjectAttachments() {
            return new HashMap<>(attachments);
        }

        @Override
        public void foreachAttachment(Consumer<Map.Entry<String, Object>> consumer) {
            for (Map.Entry<String, Object> entry : attachments.entrySet()) {
                consumer.accept(entry);
            }
        }

        @Override
        public void setAttachment(String key, String value) {
            attachments.put(key, value);
        }

        @Override
        public void setAttachment(String key, Object value) {
            attachments.put(key, value);
        }

        @Override
        public void setObjectAttachment(String key, Object value) {
            attachments.put(key, value);
        }

        @Override
        public void setAttachmentIfAbsent(String key, String value) {
            attachments.putIfAbsent(key, value);
        }

        @Override
        public void setAttachmentIfAbsent(String key, Object value) {
            attachments.putIfAbsent(key, value);
        }

        @Override
        public void setObjectAttachmentIfAbsent(String key, Object value) {
            attachments.putIfAbsent(key, value);
        }

        @Override
        public String getAttachment(String key) {
            Object value = attachments.get(key);
            return value == null ? null : value.toString();
        }

        @Override
        public Object getObjectAttachment(String key) {
            return attachments.get(key);
        }

        @Override
        public String getAttachment(String key, String defaultValue) {
            String value = getAttachment(key);
            return value == null ? defaultValue : value;
        }

        @Override
        public Object getObjectAttachment(String key, Object defaultValue) {
            Object value = attachments.get(key);
            return value == null ? defaultValue : value;
        }

        @Override
        public Invoker<?> getInvoker() {
            return null;
        }

        @Override
        public void setServiceModel(ServiceModel serviceModel) {
            // no-op
        }

        @Override
        public ServiceModel getServiceModel() {
            return null;
        }

        @Override
        public Object put(Object key, Object value) {
            return null;
        }

        @Override
        public Object get(Object key) {
            return null;
        }

        @Override
        public Map<Object, Object> getAttributes() {
            return Collections.emptyMap();
        }

        @Override
        public void addInvokedInvoker(Invoker<?> invoker) {
            // no-op
        }

        @Override
        public List<Invoker<?>> getInvokedInvokers() {
            return new ArrayList<>();
        }
    }

    /** 返回前捕获 GrayContextHolder 灰度版本的 Invoker 假实现 */
    private static final class FakeInvoker implements Invoker<Object> {

        @Override
        public Class<Object> getInterface() {
            return Object.class;
        }

        @Override
        public URL getUrl() {
            return URL.valueOf("dubbo://localhost:20880/io.a.Api");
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
            // Provider 侧模拟：invoke 返回前 Holder 应已恢复
            return new AppResponse(GrayContextHolder.getGrayVersion());
        }
    }
}
