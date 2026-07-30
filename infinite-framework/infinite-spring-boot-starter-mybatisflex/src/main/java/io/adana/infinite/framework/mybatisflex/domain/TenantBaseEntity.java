package io.adana.infinite.framework.mybatisflex.domain;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.core.activerecord.Model;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 拓展多租户的 BaseEntity 基类
 *
 * <p>继承此类的实体对应的表会自动进行租户隔离（通过 MyBatis-Flex TenantManager）。
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
public abstract class TenantBaseEntity<T extends Model<T>> extends BaseEntity<T> {

    /** 多租户编号 */
    @Column(value = "tenant_id", tenantId = true)
    private Long tenantId;
}
