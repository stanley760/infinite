package io.adana.infinite.framework.rpc.loadbalance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.adana.infinite.framework.common.domain.consts.GrayConstants;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.apache.dubbo.common.URL;
import org.apache.dubbo.rpc.AppResponse;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.Result;
import org.apache.dubbo.rpc.model.ServiceModel;
import org.junit.jupiter.api.Test;

/**
 * Dubbo 灰度负载均衡测试。
 *
 * <p>契约：attachment x-gray-version 存在且存在 gray-version 参数匹配的 provider 时只在该子集内随机； 无 attachment
 * 或无匹配实例时回退全量实例；空 invoker 列表返回 null。
 *
 * <p>本沙箱 Mockito MockMaker 初始化失败，故用手写 Fake 替代 mock。
 *
 * @author stanley
 */
class GrayLoadBalanceTest {

    private static final URL CONSUMER_URL = URL.valueOf("consumer://localhost/io.a.Api");

    private Invoker<Object> invokerOf(String grayVersionParam) {
        String url = "dubbo://localhost:20880/io.a.Api";
        if (grayVersionParam != null) {
            url += "?" + GrayConstants.DUBBO_PARAM_GRAY_VERSION + "=" + grayVersionParam;
        }
        return new FakeInvoker(URL.valueOf(url));
    }

    private Invocation invocationWith(String grayVersion) {
        return new FakeInvocation(grayVersion);
    }

    @Test
    void select_matchesGrayVersion() {
        Invoker<Object> stable = invokerOf(null);
        Invoker<Object> gray = invokerOf("v2");

        Invoker<Object> selected =
                new GrayLoadBalance()
                        .select(List.of(stable, gray), CONSUMER_URL, invocationWith("v2"));
        assertEquals("v2", selected.getUrl().getParameter(GrayConstants.DUBBO_PARAM_GRAY_VERSION));
    }

    @Test
    void select_noAttachment_returnsAnyInvoker() {
        Invoker<Object> stable = invokerOf(null);
        Invoker<Object> gray = invokerOf("v2");

        Invoker<Object> selected =
                new GrayLoadBalance()
                        .select(List.of(stable, gray), CONSUMER_URL, invocationWith(null));
        assertNotNull(selected);
    }

    @Test
    void select_noMatch_fallbackToAll() {
        Invoker<Object> stable = invokerOf(null);

        Invoker<Object> selected =
                new GrayLoadBalance().select(List.of(stable), CONSUMER_URL, invocationWith("v9"));
        assertNotNull(selected); // 回退全量，不拒绝
    }

    @Test
    void select_emptyInvokers_returnsNull() {
        assertNull(new GrayLoadBalance().select(List.of(), CONSUMER_URL, invocationWith("v2")));
    }

    /** 携带固定 URL 的 Invoker 假实现 */
    private static final class FakeInvoker implements Invoker<Object> {

        private final URL url;

        private FakeInvoker(URL url) {
            this.url = url;
        }

        @Override
        public Class<Object> getInterface() {
            return Object.class;
        }

        @Override
        public URL getUrl() {
            return url;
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
            return new AppResponse("ok");
        }
    }

    /** 灰度版本 attachment 可配置的最小 Invocation 假实现 */
    private static final class FakeInvocation implements Invocation {

        private final String grayVersion;

        private FakeInvocation(String grayVersion) {
            this.grayVersion = grayVersion;
        }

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
            Map<String, String> attachments = new HashMap<>();
            if (grayVersion != null) {
                attachments.put(GrayConstants.HEADER_GRAY_VERSION, grayVersion);
            }
            return attachments;
        }

        @Override
        public Map<String, Object> getObjectAttachments() {
            return new HashMap<>(getAttachments());
        }

        @Override
        public Map<String, Object> copyObjectAttachments() {
            return new HashMap<>(getAttachments());
        }

        @Override
        public void foreachAttachment(Consumer<Map.Entry<String, Object>> consumer) {
            // no-op
        }

        @Override
        public void setAttachment(String key, String value) {
            // no-op
        }

        @Override
        public void setAttachment(String key, Object value) {
            // no-op
        }

        @Override
        public void setObjectAttachment(String key, Object value) {
            // no-op
        }

        @Override
        public void setAttachmentIfAbsent(String key, String value) {
            // no-op
        }

        @Override
        public void setAttachmentIfAbsent(String key, Object value) {
            // no-op
        }

        @Override
        public void setObjectAttachmentIfAbsent(String key, Object value) {
            // no-op
        }

        @Override
        public String getAttachment(String key) {
            return GrayConstants.HEADER_GRAY_VERSION.equals(key) ? grayVersion : null;
        }

        @Override
        public Object getObjectAttachment(String key) {
            return getAttachment(key);
        }

        @Override
        public String getAttachment(String key, String defaultValue) {
            String value = getAttachment(key);
            return value == null ? defaultValue : value;
        }

        @Override
        public Object getObjectAttachment(String key, Object defaultValue) {
            Object value = getObjectAttachment(key);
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
}
