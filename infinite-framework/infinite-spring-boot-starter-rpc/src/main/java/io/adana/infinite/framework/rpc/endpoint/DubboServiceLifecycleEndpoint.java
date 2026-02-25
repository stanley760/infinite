package io.adana.infinite.framework.rpc.endpoint;

import io.adana.infinite.framework.rpc.manager.DubboServiceLifecycleManager;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.actuate.endpoint.web.annotation.WebEndpoint;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.Map;

/**
 * Dubbo 服务生命周期管理 Actuator 端点
 * 提供服务上线、下线、状态查询等 REST API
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
     * <p>
     * GET /actuator/dubbo/services
     * </p>
     * @return 服务列表
     */
    @GetMapping("/services")
    public ResponseEntity<ApiResponse<Map<String, ServiceBeanInfo>>> services() {
        try {
            Map<String, ServiceBeanInfo> services = lifecycleManager.getAllServices();
            return ResponseEntity.ok(ApiResponse.success(services));
        } catch (Exception e) {
            log.error("Failed to get services", e);
            return ResponseEntity.status(500)
                    .body(ApiResponse.error(500, "Failed to get services: " + e.getMessage()));
        }
    }

    /**
     * 查询指定服务状态
     * <p>
     * GET /actuator/dubbo/services/{serviceKey}
     * </p>
     * @param serviceKey 服务唯一标识 (需要 URL 编码)
     * @return 服务信息
     */
    @GetMapping("/services/{serviceKey}")
    public ResponseEntity<ApiResponse<ServiceBeanInfo>> getService(@PathVariable String serviceKey) {
        try {
            Map<String, ServiceBeanInfo> allServices = lifecycleManager.getAllServices();
            ServiceBeanInfo serviceInfo = allServices.get(serviceKey);
            if (serviceInfo == null) {
                return ResponseEntity.status(404)
                        .body(ApiResponse.error(404, "Service not found: " + serviceKey));
            }
            return ResponseEntity.ok(ApiResponse.success(serviceInfo));
        } catch (Exception e) {
            log.error("Failed to get service: {}", serviceKey, e);
            return ResponseEntity.status(500)
                    .body(ApiResponse.error(500, "Failed to get service: " + e.getMessage()));
        }
    }
    @GetMapping("/services/online/all")
    public ResponseEntity<ApiResponse<String>> onlineAllServices() {
        try {
            lifecycleManager.onlineAllServices();
            return ResponseEntity.ok(ApiResponse.success("All services online successfully"));
        } catch (Exception e) {
            log.error("Failed to online all services", e);
            return ResponseEntity.status(500)
                    .body(ApiResponse.error(500, "Failed to online all services: " + e.getMessage()));
        }
    }

    @GetMapping("/services/offline/all")
    public ResponseEntity<ApiResponse<String>> offlineAllServices() {
        try {
            lifecycleManager.offlineAllServices();
            return ResponseEntity.ok(ApiResponse.success("All services offline successfully"));
        } catch (Exception e) {
            log.error("Failed to offline all services", e);
            return ResponseEntity.status(500)
                    .body(ApiResponse.error(500, "Failed to offline all services: " + e.getMessage()));
        }
    }

    /**
     * 上线指定服务
     * <p>
     * POST /actuator/dubbo/services/{serviceKey}/online
     * </p>
     * @param serviceKey 服务唯一标识 (需要 URL 编码)
     * @return 操作结果
     */
    @PostMapping("/services/{serviceKey}/online")
    public ResponseEntity<ApiResponse<String>> online(@PathVariable String serviceKey) {
        try {
            lifecycleManager.onlineService(serviceKey);
            return ResponseEntity.ok(ApiResponse.success("Service online successfully: " + serviceKey));
        } catch (IllegalArgumentException e) {
            log.warn("Service not found: {}", serviceKey);
            return ResponseEntity.status(404)
                    .body(ApiResponse.error(404, e.getMessage()));
        } catch (Exception e) {
            log.error("Failed to online service: {}", serviceKey, e);
            return ResponseEntity.status(500)
                    .body(ApiResponse.error(500, "Failed to online service: " + e.getMessage()));
        }
    }

    /**
     * 下线指定服务
     * <p>
     * POST /actuator/dubbo/services/{serviceKey}/offline
     * </p>
     * @param serviceKey 服务唯一标识 (需要 URL 编码)
     * @return 操作结果
     */
    @PostMapping("/services/{serviceKey}/offline")
    public ResponseEntity<ApiResponse<String>> offline(@PathVariable String serviceKey) {
        try {
            lifecycleManager.offlineService(serviceKey);
            return ResponseEntity.ok(ApiResponse.success("Service offline successfully: " + serviceKey));
        } catch (IllegalArgumentException e) {
            log.warn("Service not found: {}", serviceKey);
            return ResponseEntity.status(404)
                    .body(ApiResponse.error(404, e.getMessage()));
        } catch (Exception e) {
            log.error("Failed to offline service: {}", serviceKey, e);
            return ResponseEntity.status(500)
                    .body(ApiResponse.error(500, "Failed to offline service: " + e.getMessage()));
        }
    }

    /**
     * API 响应包装类
     *
     * @param <T> 响应数据类型
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ApiResponse<T> {
        private int code;
        private String message;
        private T data;

        public static <T> ApiResponse<T> success(T data) {
            return new ApiResponse<>(200, "Success", data);
        }

        public static <T> ApiResponse<T> error(int code, String message) {
            return new ApiResponse<>(code, message, null);
        }
    }
}
