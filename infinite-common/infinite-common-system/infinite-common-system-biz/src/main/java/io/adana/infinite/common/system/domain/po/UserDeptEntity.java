package io.adana.infinite.common.system.domain.po;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.adana.infinite.common.dependencies.domain.po.BaseEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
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
@TableName(value = "t_user_dept", schema = "infinite")
@ApiModel(value = "用户部门关联表", description = "用户与部门关联关系")
public class UserDeptEntity extends BaseEntity<UserDeptEntity> implements Serializable {

    private static final long serialVersionUID = -1800309795965386018L;

    @ApiModelProperty("用户主键id")
    @TableField("user_id")
    private Long userId;

    @ApiModelProperty("部门主键id")
    @TableField("dept_id")
    private Long deptId;
}
