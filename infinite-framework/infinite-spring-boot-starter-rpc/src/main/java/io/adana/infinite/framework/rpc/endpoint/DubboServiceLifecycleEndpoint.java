package io.adana.infinite.framework.rpc.endpoint;

import io.adana.infinite.framework.rpc.manager.DubboServiceLifecycleManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.actuate.endpoint.annotation.DeleteOperation;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.boot.actuate.endpoint.annotation.Selector;
import org.springframework.boot.actuate.endpoint.annotation.WriteOperation;
import org.springframework.boot.actuate.endpoint.web.annotation.WebEndpoint;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.util.Map;

/**
 * Dubbo 服务生命周期管理 Actuator 端点
 * <p>
 * 提供服务上线、下线、状态查询等操作，使用标准 Actuator 端点注解。
 * <p>
 * 端点路径映射：
 * <ul>
 *   <li>GET  /actuator/dubbo/services              — 查询所有服务列表</li>
 *   <li>GET  /actuator/dubbo/services/{serviceKey}  — 查询指定服务状态</li>
 *   <li>POST /actuator/dubbo/services/{serviceKey}/online   — 上线指定服务</li>
 *   <li>POST /actuator/dubbo/services/{serviceKey}/offline  — 下线指定服务</li>
 *   <li>POST /actuator/dubbo/services/online/all            — 上线所有服务</li>
 *   <li>POST /actuator/dubbo/services/offline/all          — 下线所有服务</li>
 * </ul>
 *
 * @author infinite
 */
@Slf4j
@WebEndpoint(id = "dubbo")
@ConditionalOnProperty(prefix = "infinite.rpc.lifecycle", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DubboServiceLifecycleEndpoint {

    private final DubboServiceLifecycleManager lifecycleManager;

    public DubboServiceLifecycleEndpoint(DubboServiceLifecycleManager lifecycleManager) {
        this.lifecycleManager = lifecycleManager;
    }

    /**
     * 查询所有服务列表
     */
    @ReadOperation
    public Map<String, ServiceBeanInfo> services() {
        return lifecycleManager.getAllServices();
    }

    /**
     * 查询指定服务状态
     */
    @ReadOperation
    public ServiceBeanInfo getService(@Selector String serviceKey) {
        Map<String, ServiceBeanInfo> allServices = lifecycleManager.getAllServices();
        ServiceBeanInfo serviceInfo = allServices.get(serviceKey);
        if (serviceInfo == null) {
            log.warn("Service not found: {}", serviceKey);
        }
        return serviceInfo;
    }

    /**
     * 上线指定服务
     */
    @WriteOperation
    public String online(@Selector String serviceKey) {
        try {
            lifecycleManager.onlineService(serviceKey);
            return "Service online successfully: " + serviceKey;
        } catch (IllegalArgumentException e) {
            log.warn("Service not found: {}", serviceKey);
            return "Service not found: " + serviceKey;
        } catch (Exception e) {
            log.error("Failed to online service: {}", serviceKey, e);
            return "Failed to online service: " + e.getMessage();
        }
    }

    /**
     * 下线指定服务
     */
    @WriteOperation
    public String offline(@Selector String serviceKey) {
        try {
            lifecycleManager.offlineService(serviceKey);
            return "Service offline successfully: " + serviceKey;
        } catch (IllegalArgumentException e) {
            log.warn("Service not found: {}", serviceKey);
            return "Service not found: " + serviceKey;
        } catch (Exception e) {
            log.error("Failed to offline service: {}", serviceKey, e);
            return "Failed to offline service: " + e.getMessage();
        }
    }

    /**
     * 上线所有服务
     */
    @WriteOperation
    public String onlineAll() {
        try {
            lifecycleManager.onlineAllServices();
            return "All services online successfully";
        } catch (Exception e) {
            log.error("Failed to online all services", e);
            return "Failed to online all services: " + e.getMessage();
        }
    }

    /**
     * 下线所有服务
     */
    @WriteOperation
    public String offlineAll() {
        try {
            lifecycleManager.offlineAllServices();
            return "All services offline successfully";
        } catch (Exception e) {
            log.error("Failed to offline all services", e);
            return "Failed to offline all services: " + e.getMessage();
        }
    }
}
