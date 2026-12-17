package io.adana.infinite.system.infrastructure.persistence.cache;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.mybatisflex.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 应用级治理模式实体（P3）：OBSERVE-观察 / ENFORCE-强制。
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_cache_governance_mode", schema = "infinite")
public class CacheGovernanceModeEntity extends BaseEntity<CacheGovernanceModeEntity> {

    @Column("app_name")
    private String appName;

    @Column("mode")
    private String mode;
}
