package io.adana.infinite.system.infrastructure.persistence.dept;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.mybatisflex.domain.TenantBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 部门实体
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_dept", schema = "infinite")
public class DeptEntity extends TenantBaseEntity<DeptEntity> {

    @Column("name")
    private String name;

    @Column("parent_id")
    private Long parentId;

    @Column("sort")
    private Integer sort;

    @Column("leader_user_id")
    private Long leaderUserId;

    @Column("phone")
    private String phone;

    @Column("email")
    private String email;

    /** 状态：{@link io.adana.infinite.framework.common.domain.enums.CommonStatusEnum} */
    @Column("status")
    private Integer status;
}
