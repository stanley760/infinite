package io.adana.infinite.system.infrastructure.persistence.cache;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.mybatisflex.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 缓存参数覆盖实体（P2，应用级全量清单语义）。
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_cache_config_override", schema = "infinite")
public class CacheConfigOverrideEntity extends BaseEntity<CacheConfigOverrideEntity> {

    @Column("app_name")
    private String appName;

    @Column("group_name")
    private String groupName;

    @Column("cache_name")
    private String cacheName;

    @Column("expire_ms")
    private Long expireMs;

    @Column("cache_null_value")
    private Boolean cacheNullValue;

    @Column("penetration_protect")
    private Boolean penetrationProtect;

    @Column("penetration_protect_timeout_ms")
    private Long penetrationProtectTimeoutMs;

    @Column("enabled")
    private Boolean enabled;
}
