package io.adana.infinite.framework.rpc.event;

import io.adana.infinite.framework.rpc.endpoint.ServiceBeanInfo;
import org.springframework.context.ApplicationEvent;

/**
 * 服务下线事件
 *
 * @author infinite
 */
public class ServiceOfflineEvent extends ApplicationEvent {

    private final ServiceBeanInfo serviceInfo;

    public ServiceOfflineEvent(Object source, ServiceBeanInfo serviceInfo) {
        super(source);
        this.serviceInfo = serviceInfo;
    }

    public ServiceBeanInfo getServiceInfo() {
        return serviceInfo;
    }
}
