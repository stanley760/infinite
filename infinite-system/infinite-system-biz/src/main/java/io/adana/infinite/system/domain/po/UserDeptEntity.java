package io.adana.infinite.system.domain.po;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.web.domain.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * @author ywb
 * @description: 用户与部门关系
 * @datetime 2022-11-28 17:04
 * @version: 1.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_user_dept", schema = "infinite")
@Schema(description = "用户与部门关联关系")
public class UserDeptEntity extends BaseEntity<UserDeptEntity> implements Serializable {

    private static final long serialVersionUID = -1800309795965386018L;

    @Schema(description= "用户主键id")
    @Column("user_id")
    private Long userId;

    @Schema(description = "部门主键id")
    @Column("dept_id")
    private Long deptId;
}
