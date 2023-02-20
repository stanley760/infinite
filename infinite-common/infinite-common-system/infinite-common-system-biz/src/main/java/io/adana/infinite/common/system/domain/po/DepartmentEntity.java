package io.adana.infinite.common.system.domain.po;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.adana.infinite.common.dependencies.domain.po.BaseEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @author sakura
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "t_dept", schema = "infinite")
@ApiModel(value = "部门实体", description = "部门信息")
public class DepartmentEntity extends BaseEntity<DepartmentEntity> {

    /**
     * 父级部门id
     */
    @ApiModelProperty(value = "父级部门id", allowableValues = "一级部门为0")
    @TableField("parent_id")
    private Long parentId;

    /**
     * 父级部门名称
     */
    @ApiModelProperty("父级部门名称")
    @TableField("parent_name")
    private String parentName;

    @ApiModelProperty("祖级部门id")
    @TableField("ancestors")
    private String ancestors;

    /**
     * 部门名称
     */
    @ApiModelProperty("部门名称")
    @TableField("dept_name")
    private String deptName;

    /**
     * 部门编号
     */
    @ApiModelProperty("部门编号")
    @TableField("dept_no")
    private String deptNo;

    /**
     * 排序
     */
    @ApiModelProperty("排序")
    @TableField("sort")
    private Integer sortNum;

    /**
     * 部门负责人名称
     */
    @ApiModelProperty("部门负责人名称")
    @TableField("leader_name")
    private String leaderName;

    /**
     * 部门负责人id
     */
    @ApiModelProperty("部门负责人id")
    @TableField("leader_id")
    private Long leaderId;

    /**
     * 部门负责人工号
     */
    @ApiModelProperty("部门负责人工号")
    @TableField("leader_no")
    private String leaderNo;

    @ApiModelProperty("联系信息")
    @TableField("connect_info")
    private String connectInfo;
}
