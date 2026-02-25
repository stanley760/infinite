package io.adana.infinite.framework.rpc.event;

import io.adana.infinite.framework.rpc.endpoint.ServiceBeanInfo;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * 服务上线事件
 *
 * @author infinite
 */
@Getter
public class ServiceOnlineEvent extends ApplicationEvent {

    private final ServiceBeanInfo serviceInfo;

    public ServiceOnlineEvent(Object source, ServiceBeanInfo serviceInfo) {
        super(source);
        this.serviceInfo = serviceInfo;
    }

}
