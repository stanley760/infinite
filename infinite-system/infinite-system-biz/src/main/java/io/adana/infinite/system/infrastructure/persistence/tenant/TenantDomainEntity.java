package io.adana.infinite.system.infrastructure.persistence.tenant;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.mybatisflex.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 租户域名 Entity
 *
 * <p>全局表，不进行租户隔离：一个域名只能绑定一个租户（{@code uk_domain}）， 登录页按访问域名识别租户时查询本表。查询须在 {@code
 * TenantUtils.executeIgnore} 中执行。
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_tenant_domain", schema = "infinite")
public class TenantDomainEntity extends BaseEntity<TenantDomainEntity> {

    /** 域名类型 - 自定义域名 */
    public static final Integer TYPE_CUSTOM = 1;

    /** 租户编号 */
    @Column("tenant_id")
    private Long tenantId;

    /** 绑定域名（小写，不含协议与端口） */
    @Column("domain")
    private String domain;

    /** 域名类型：{@link #TYPE_CUSTOM} */
    @Column("type")
    private Integer type;
}
