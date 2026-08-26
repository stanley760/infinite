package io.adana.infinite.framework.rpc.loadbalance;

import io.adana.infinite.framework.common.domain.consts.GrayConstants;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.apache.dubbo.common.URL;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.RpcException;
import org.apache.dubbo.rpc.cluster.LoadBalance;

/**
 * Dubbo 灰度负载均衡
 *
 * <p>按 invocation attachment[x-gray-version]（由 ContextPropagationConsumerFilter 透传）匹配 provider URL
 * 参数 gray-version（灰度实例通过 dubbo.provider.parameters.gray-version 标记）； 无 attachment 或无匹配实例时回退全量实例随机（与
 * Dubbo RandomLoadBalance 语义一致）。
 *
 * <p>启用方式（消费端显式配置，不做隐式默认）：
 *
 * <pre>
 * dubbo:
 *   consumer:
 *     loadbalance: infiniteGray
 * </pre>
 *
 * @author stanley
 */
public class GrayLoadBalance implements LoadBalance {

    @Override
    public <T> Invoker<T> select(List<Invoker<T>> invokers, URL url, Invocation invocation)
            throws RpcException {
        if (invokers == null || invokers.isEmpty()) {
            return null;
        }
        List<Invoker<T>> candidates = invokers;
        String targetVersion = invocation.getAttachment(GrayConstants.HEADER_GRAY_VERSION);
        if (targetVersion != null && !targetVersion.isEmpty()) {
            List<Invoker<T>> matched =
                    invokers.stream()
                            .filter(
                                    invoker ->
                                            targetVersion.equals(
                                                    invoker.getUrl()
                                                            .getParameter(
                                                                    GrayConstants
                                                                            .DUBBO_PARAM_GRAY_VERSION)))
                            .toList();
            if (!matched.isEmpty()) {
                candidates = matched;
            }
        }
        return candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
    }
}
