package io.adana.infinite.framework.rpc.endpoint;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Dubbo 服务信息 DTO
 * <p>
 * 包含服务静态配置信息和运行时指标数据
 *
 * @author infinite
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceBeanInfo {

    /**
     * 服务唯一标识 (interface:version:group)
     */
    private String serviceKey;

    /**
     * 服务接口全限定名
     */
    private String interfaceName;

    /**
     * 服务版本
     */
    private String version;

    /**
     * 服务分组
     */
    private String group;

    /**
     * 服务状态: ONLINE/OFFLINE
     */
    private ServiceStatus status;

    /**
     * 服务是否已导出
     */
    private boolean exported;

    /**
     * 服务协议
     */
    private String protocol;

    /**
     * 服务端口
     */
    private Integer port;

    /**
     * 服务附加参数
     */
    private Map<String, String> parameters;

    // ==================== 运行时指标（由 dubbo-metrics-default 收集） ====================

    /**
     * 总请求数
     */
    private Long totalRequests;

    /**
     * 成功请求数
     */
    private Long successiveRequests;

    /**
     * 失败请求数
     */
    private Long failedRequests;

    /**
     * 每秒查询率 (QPS)
     */
    private Double qps;

    /**
     * 平均响应时间 (ms)
     */
    private Double avgRt;

    /**
     * 活跃连接数
     */
    private Integer activeConnections;

    /**
     * 服务状态枚举
     */
    public enum ServiceStatus {
        ONLINE,
        OFFLINE
    }
}
