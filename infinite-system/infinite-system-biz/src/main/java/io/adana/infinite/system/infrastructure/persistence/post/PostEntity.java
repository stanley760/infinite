package io.adana.infinite.system.infrastructure.persistence.post;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.mybatisflex.domain.TenantBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 岗位实体
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_post", schema = "infinite")
public class PostEntity extends TenantBaseEntity<PostEntity> {

    @Column("code")
    private String code;

    @Column("name")
    private String name;

    @Column("sort")
    private Integer sort;

    /** 状态：{@link io.adana.infinite.framework.common.domain.enums.CommonStatusEnum} */
    @Column("status")
    private Integer status;

    @Column("remark")
    private String remark;
}
