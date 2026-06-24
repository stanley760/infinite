package io.adana.infinite.gateway.filter.loadbalancer;

import com.alibaba.cloud.nacos.balancer.NacosBalancer;
import io.adana.infinite.framework.common.utils.EnvUtil;
import io.adana.infinite.framework.common.utils.collection.CollectionUtil;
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
 * <p>根据请求 header[version] 匹配服务实例 metadata[version]：
 *
 * <ol>
 *   <li>假如请求的 header[version] 为空，则不进行筛选，所有服务实例都参与选择
 *   <li>如果 metadata[version] 都不匹配，则不进行筛选，所有服务实例都参与选择
 *   <li>匹配到的实例列表，按 Nacos weight 进行随机权重选择
 * </ol>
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

    private static final String VERSION = "version";

    /** 用于获取 serviceId 对应的服务实例的列表 */
    private final ObjectProvider<ServiceInstanceListSupplier> serviceInstanceListSupplierProvider;

    /**
     * 需要获取的服务实例名
     *
     * <p>暂时用于打印 logger 日志
     */
    private final String serviceId;

    @Override
    public Mono<Response<ServiceInstance>> choose(Request request) {
        // 获得 HttpHeaders 属性，实现从 header 中获取 version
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

        // 筛选满足 version 条件的实例列表
        String version = headers.getFirst(VERSION);
        List<ServiceInstance> chooseInstances;
        if (StringUtils.isEmpty(version)) {
            chooseInstances = instances;
        } else {
            chooseInstances =
                    CollectionUtil.filterList(
                            instances,
                            instance -> version.equals(instance.getMetadata().get("version")));
            if (CollectionUtils.isEmpty(chooseInstances)) {
                log.warn(
                        "[getInstanceResponse][serviceId({}) 没有满足版本({})的服务实例列表，直接使用所有服务实例列表]",
                        serviceId,
                        version);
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
