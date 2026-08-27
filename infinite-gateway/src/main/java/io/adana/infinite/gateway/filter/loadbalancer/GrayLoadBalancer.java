package io.adana.infinite.gateway.filter.loadbalancer;

import com.alibaba.cloud.nacos.balancer.NacosBalancer;
import io.adana.infinite.framework.common.utils.EnvUtil;
import io.adana.infinite.framework.common.utils.collection.CollectionUtil;
import io.adana.infinite.gateway.gray.GrayRouteResolver;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.*;
import org.springframework.cloud.loadbalancer.core.NoopServiceInstanceListSupplier;
import org.springframework.cloud.loadbalancer.core.ReactorServiceInstanceLoadBalancer;
import org.springframework.cloud.loadbalancer.core.ServiceInstanceListSupplier;
import org.springframework.http.HttpHeaders;
import org.springframework.util.CollectionUtils;
import reactor.core.publisher.Mono;

/**
 * 灰度负载均衡器。
 *
 * <p>版本筛选依据由 {@link GrayRouteResolver} 在构造前计算并传入的灰度决策（{@code grayDecision}，来源：显式 header[version] /
 * force 白名单 / versions 权重随机）：
 *
 * <ol>
 *   <li>决策为空（null），则不进行版本筛选，所有服务实例都参与选择（既有行为）
 *   <li>决策非空且存在 metadata[version] 匹配的实例，则仅匹配实例参与选择
 *   <li>决策非空但无匹配实例：STRICT（严格回退）返回 {@link EmptyResponse} 拒绝请求；ALL （宽松回退）回退全量实例
 * </ol>
 *
 * <p>版本筛选后仍执行 tag 过滤，再按 Nacos weight 进行随机权重选择。
 *
 * <p>权重来源（优先级从高到低）：
 *
 * <ol>
 *   <li>metadata["nacos.weight"] — Nacos 控制台设置的实例权重
 *   <li>反射读取 NacosServiceInstance.getWeight() — Nacos 原生权重
 *   <li>默认 1.0
 * </ol>
 *
 * @author stanley
 */
@RequiredArgsConstructor
@Slf4j
public class GrayLoadBalancer implements ReactorServiceInstanceLoadBalancer {

    /** 用于获取 serviceId 对应的服务实例的列表 */
    private final ObjectProvider<ServiceInstanceListSupplier> serviceInstanceListSupplierProvider;

    /**
     * 需要获取的服务实例名
     *
     * <p>暂时用于打印 logger 日志
     */
    private final String serviceId;

    /** 本次请求的灰度决策（由 {@link GrayRouteResolver} 计算）；null 表示不做版本筛选（既有行为） */
    private final GrayRouteResolver.Decision grayDecision;

    @Override
    public Mono<Response<ServiceInstance>> choose(Request request) {
        // 获得 HttpHeaders 属性，用于 tag 过滤（版本筛选已由 grayDecision 承担）
        HttpHeaders headers =
                ((RequestDataContext) request.getContext()).getClientRequest().getHeaders();
        // 选择实例
        ServiceInstanceListSupplier supplier =
                serviceInstanceListSupplierProvider.getIfAvailable(
                        NoopServiceInstanceListSupplier::new);
        return supplier.get(request).next().map(list -> getInstanceResponse(list, headers));
    }

    private Response<ServiceInstance> getInstanceResponse(
            List<ServiceInstance> instances, HttpHeaders headers) {
        // 如果服务实例为空，则直接返回
        if (CollectionUtils.isEmpty(instances)) {
            log.warn("[getInstanceResponse][serviceId({}) 服务实例列表为空]", serviceId);
            return new EmptyResponse();
        }

        // 筛选满足灰度决策版本的实例列表
        List<ServiceInstance> chooseInstances = instances;
        if (grayDecision != null) {
            chooseInstances =
                    CollectionUtil.filterList(
                            instances,
                            instance ->
                                    grayDecision
                                            .version()
                                            .equals(instance.getMetadata().get("version")));
            if (CollectionUtils.isEmpty(chooseInstances)) {
                if (grayDecision.strict()) {
                    log.warn(
                            "[getInstanceResponse][serviceId({}) 严格模式下没有版本({})的服务实例，拒绝请求]",
                            serviceId,
                            grayDecision.version());
                    return new EmptyResponse();
                }
                log.warn(
                        "[getInstanceResponse][serviceId({}) 没有满足版本({})的服务实例列表，直接使用所有服务实例列表]",
                        serviceId,
                        grayDecision.version());
                chooseInstances = instances;
            }
        }

        // 基于 tag 过滤实例列表
        chooseInstances = filterTagServiceInstances(chooseInstances, headers);

        // 随机 + 权重获取实例列表
        return new DefaultResponse(NacosBalancer.getHostByRandomWeight3(chooseInstances));
    }

    /**
     * 基于 tag 请求头，过滤匹配 tag 的服务实例列表
     *
     * <p>copy from EnvLoadBalancerClient
     *
     * @param instances 服务实例列表
     * @param headers 请求头
     * @return 服务实例列表
     */
    private List<ServiceInstance> filterTagServiceInstances(
            List<ServiceInstance> instances, HttpHeaders headers) {
        // 情况一，没有 tag 时，过滤掉有 tag 的节点。目的：避免 test 环境，打到本地有 tag 的实例
        String tag = EnvUtil.getTag(headers);
        if (StringUtils.isEmpty(tag)) {
            List<ServiceInstance> chooseInstances =
                    CollectionUtil.filterList(
                            instances, instance -> StringUtils.isEmpty(EnvUtil.getTag(instance)));
            // 【重要】补充说明：如果希望在 chooseInstances 为空时，不允许打到有 tag 的实例，可以取消注释下面的代码
            if (CollectionUtils.isEmpty(chooseInstances)) {
                log.warn(
                        "[filterTagServiceInstances][serviceId({}) 没有不带 tag 的服务实例列表，直接使用所有服务实例列表]",
                        serviceId);
                chooseInstances = instances;
            }
            return chooseInstances;
        }

        // 情况二，有 tag 时，使用 tag 匹配服务实例
        List<ServiceInstance> chooseInstances =
                CollectionUtil.filterList(
                        instances, instance -> tag.equals(EnvUtil.getTag(instance)));
        if (CollectionUtils.isEmpty(chooseInstances)) {
            log.warn(
                    "[filterTagServiceInstances][serviceId({}) 没有满足 tag({}) 的服务实例列表，直接使用所有服务实例列表]",
                    serviceId,
                    tag);
            chooseInstances = instances;
        }
        return chooseInstances;
    }
}
