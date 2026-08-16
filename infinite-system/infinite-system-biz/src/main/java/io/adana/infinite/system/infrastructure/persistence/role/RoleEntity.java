package io.adana.infinite.system.infrastructure.persistence.role;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import com.mybatisflex.core.handler.JacksonTypeHandler;
import io.adana.infinite.framework.mybatisflex.domain.TenantBaseEntity;
import java.util.Set;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 角色实体
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_role", schema = "infinite")
public class RoleEntity extends TenantBaseEntity<RoleEntity> {

    @Column("name")
    private String name;

    @Column("code")
    private String code;

    @Column("sort")
    private Integer sort;

    @Column("data_scope")
    private Integer dataScope;

    @Column(value = "data_scope_dept_ids", typeHandler = JacksonTypeHandler.class)
    private Set<Long> dataScopeDeptIds;

    /** 状态：{@link io.adana.infinite.framework.common.domain.enums.CommonStatusEnum} */
    @Column("status")
    private Integer status;

    /** {@link io.adana.infinite.system.dto.enums.RoleTypeEnum} */
    @Column("type")
    private Integer type;

    @Column("remark")
    private String remark;

    /** 菜单ID列表（非数据库字段，从关联表加载） */
    @Column(ignore = true)
    private Set<Long> menuIds;
}
