package io.adana.infinite.framework.rpc.endpoint;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Dubbo 服务信息 DTO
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

    /**
     * 服务状态枚举
     */
    public enum ServiceStatus {
        ONLINE,
        OFFLINE
    }
}
