package io.adana.infinite.gateway.filter.loadbalancer;

import static org.junit.jupiter.api.Assertions.*;

import com.alibaba.cloud.nacos.NacosServiceInstance;
import io.adana.infinite.gateway.gray.GrayRouteResolver;
import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.DefaultRequest;
import org.springframework.cloud.client.loadbalancer.Request;
import org.springframework.cloud.client.loadbalancer.RequestData;
import org.springframework.cloud.client.loadbalancer.RequestDataContext;
import org.springframework.cloud.client.loadbalancer.Response;
import org.springframework.cloud.loadbalancer.core.ServiceInstanceListSupplier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.util.LinkedMultiValueMap;
import reactor.core.publisher.Flux;

/**
 * {@link GrayLoadBalancer} 灰度决策接入测试。
 *
 * <p>覆盖行为契约：decision 为空保持既有行为、非空且匹配则仅匹配实例、STRICT 无匹配返回 {@code EmptyResponse}、ALL（宽松）无匹配回退全量实例。
 *
 * <p>说明：本环境 Mockito mock maker 无法初始化、且本地仓库无 reactor-test， 故用手写桩 + {@code Mono.block()} 断言同步结果，语义与
 * StepVerifier 等价。
 *
 * @author stanley
 */
class GrayLoadBalancerTest {

    /**
     * 构造带版本元数据的 {@link NacosServiceInstance} 桩。
     *
     * <p>必须使用 {@link NacosServiceInstance}：NacosBalancer.getHostByRandomWeight3 会将选中实例强转为该类型， 且从
     * metadata 读取 nacos.weight / nacos.healthy（缺失会导致权重解析 NPE 或健康过滤后列表为空）。
     *
     * @param version 实例的 metadata[version]；null 表示无版本元数据
     * @return 服务实例桩
     */
    private static ServiceInstance stubInstance(String version) {
        NacosServiceInstance instance = new NacosServiceInstance();
        instance.setServiceId("infinite-system");
        instance.setHost("localhost");
        instance.setPort(9001);
        Map<String, String> metadata = new HashMap<>();
        if (version != null) {
            metadata.put("version", version);
        }
        metadata.put("nacos.weight", "1.0");
        metadata.put("nacos.healthy", "true");
        instance.setMetadata(metadata);
        return instance;
    }

    /** 固定返回预置实例列表的 supplier 桩 */
    static class StubSupplier implements ServiceInstanceListSupplier {

        private final List<ServiceInstance> instances;

        StubSupplier(List<ServiceInstance> instances) {
            this.instances = instances;
        }

        @Override
        public Flux<List<ServiceInstance>> get() {
            return Flux.just(instances);
        }

        @Override
        public String getServiceId() {
            return "infinite-system";
        }
    }

    /** 固定返回预置 supplier 的 ObjectProvider 桩（仅覆盖生产代码调用的重载） */
    static class StubProvider implements ObjectProvider<ServiceInstanceListSupplier> {

        private final ServiceInstanceListSupplier supplier;

        StubProvider(ServiceInstanceListSupplier supplier) {
            this.supplier = supplier;
        }

        @Override
        public ServiceInstanceListSupplier getIfAvailable() {
            return supplier;
        }
    }

    private GrayLoadBalancer balancerWith(
            List<ServiceInstance> instances, GrayRouteResolver.Decision decision) {
        return new GrayLoadBalancer(
                new StubProvider(new StubSupplier(instances)), "infinite-system", decision);
    }

    private Request<RequestDataContext> request() {
        HttpHeaders headers = new HttpHeaders();
        return new DefaultRequest<>(
                new RequestDataContext(
                        new RequestData(
                                HttpMethod.GET,
                                URI.create("http://x"),
                                headers,
                                new LinkedMultiValueMap<>(),
                                null),
                        "default"));
    }

    @Test
    void decisionNull_currentBehaviorPreserved() {
        GrayLoadBalancer lb = balancerWith(List.of(stubInstance("v1"), stubInstance("v2")), null);
        Response<ServiceInstance> response = lb.choose(request()).block();
        assertNotNull(response);
        assertTrue(response.hasServer());
    }

    @Test
    void decisionWeight_v2OnlyInstances() {
        GrayLoadBalancer lb =
                balancerWith(
                        List.of(stubInstance("v1"), stubInstance("v2")),
                        new GrayRouteResolver.Decision("v2", "weight", false));
        Response<ServiceInstance> response = lb.choose(request()).block();
        assertNotNull(response);
        assertEquals("v2", response.getServer().getMetadata().get("version"));
    }

    @Test
    void decisionStrict_noMatch_returnsEmptyResponse() {
        GrayLoadBalancer lb =
                balancerWith(
                        List.of(stubInstance("v1")),
                        new GrayRouteResolver.Decision("v2", "weight", true));
        Response<ServiceInstance> response = lb.choose(request()).block();
        assertNotNull(response);
        assertFalse(response.hasServer());
    }

    @Test
    void decisionLoose_noMatch_fallbackToAll() {
        GrayLoadBalancer lb =
                balancerWith(
                        List.of(stubInstance("v1"), stubInstance("v1")),
                        new GrayRouteResolver.Decision("v2", "weight", false));
        Response<ServiceInstance> response = lb.choose(request()).block();
        assertNotNull(response);
        assertTrue(response.hasServer());
    }
}
