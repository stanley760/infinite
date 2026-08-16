package io.adana.infinite.system.infrastructure.persistence.tenant;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import com.mybatisflex.core.handler.JacksonTypeHandler;
import io.adana.infinite.framework.mybatisflex.domain.BaseEntity;
import io.adana.infinite.framework.web.annotation.TenantIgnore;
import java.util.Set;
import lombok.*;

/**
 * 租户套餐Entity
 *
 * <p>全局表（{@code @TenantIgnore}），不进行租户隔离：套餐是 SaaS 平台统一定义，所有租户共享套餐池。
 *
 * @author ss
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@AllArgsConstructor
@NoArgsConstructor
@TenantIgnore
@Table(value = "t_tenant_package", schema = "infinite")
public class TenantPackageEntity extends BaseEntity<TenantPackageEntity> {

    /** 套餐名，唯一 */
    private String name;

    /**
     * 租户套餐状态
     *
     * <p>枚举 {@link io.adana.infinite.framework.common.domain.enums.CommonStatusEnum}
     */
    private Integer status;

    /** 备注 */
    private String remark;

    /** 关联的菜单编号 */
    @Column(typeHandler = JacksonTypeHandler.class)
    private Set<Long> menuIds;
}
