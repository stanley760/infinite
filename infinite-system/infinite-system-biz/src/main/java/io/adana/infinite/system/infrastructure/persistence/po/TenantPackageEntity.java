package io.adana.infinite.system.infrastructure.persistence.po;


import com.mybatisflex.annotation.Column;
import com.mybatisflex.core.handler.JacksonTypeHandler;
import io.adana.infinite.framework.web.annotation.TenantIgnore;
import io.adana.infinite.framework.web.domain.po.BaseEntity;
import lombok.*;

import java.util.Set;

/**
 * 租户套餐 DO
 *
 * @author 芋道源码
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@AllArgsConstructor
@NoArgsConstructor
@TenantIgnore
public class TenantPackageEntity extends BaseEntity<TenantPackageEntity> {

    /**
     * 套餐名，唯一
     */
    private String name;
    /**
     * 租户套餐状态
     *
     * 枚举 {@link io.adana.infinite.framework.common.domain.enums.CommonStatusEnum}
     */
    private Integer status;
    /**
     * 备注
     */
    private String remark;
    /**
     * 关联的菜单编号
     */
    @Column(typeHandler = JacksonTypeHandler.class)
    private Set<Long> menuIds;

}
