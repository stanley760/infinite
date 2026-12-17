package io.adana.infinite.system.infrastructure.persistence.cache;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.mybatisflex.domain.BaseEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 缓存实例注册实体。
 *
 * <p>运维监控数据，按 t_menu 先例不做租户自动隔离；tenant_id 仅作信息展示。
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_cache_instance", schema = "infinite")
public class CacheInstanceEntity extends BaseEntity<CacheInstanceEntity> {

    @Column("app_name")
    private String appName;

    @Column("instance_id")
    private String instanceId;

    @Column("tenant_id")
    private Long tenantId;

    @Column("group_name")
    private String groupName;

    @Column("cache_name")
    private String cacheName;

    @Column("cache_type")
    private String cacheType;

    @Column("client_type")
    private String clientType;

    @Column("key_prefix")
    private String keyPrefix;

    @Column("expire_ms")
    private Long expireMs;

    /** 状态：1在线 0离线（心跳超时判定） */
    @Column("status")
    private Integer status;

    @Column("last_heartbeat")
    private LocalDateTime lastHeartbeat;
}
