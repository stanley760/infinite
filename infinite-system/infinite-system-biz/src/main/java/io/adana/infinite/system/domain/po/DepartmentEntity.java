package io.adana.infinite.system.domain.po;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.web.domain.BaseEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @author sakura
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Table(value = "t_dept", schema = "infinite")
@ApiModel(value = "部门实体", description = "部门信息")
public class DepartmentEntity extends BaseEntity<DepartmentEntity> {

    /**
     * 父级部门id
     */
    @ApiModelProperty(value = "父级部门id", allowableValues = "一级部门为0")
    @Column("parent_id")
    private Long parentId;

    /**
     * 父级部门名称
     */
    @ApiModelProperty("父级部门名称")
    @Column("parent_name")
    private String parentName;

    @ApiModelProperty("祖级部门id")
    @Column("ancestors")
    private String ancestors;

    /**
     * 部门名称
     */
    @ApiModelProperty("部门名称")
    @Column("dept_name")
    private String deptName;

    /**
     * 部门编号
     */
    @ApiModelProperty("部门编号")
    @Column("dept_no")
    private String deptNo;

    /**
     * 排序
     */
    @ApiModelProperty("排序")
    @Column("sort")
    private Integer sortNum;

    /**
     * 部门负责人名称
     */
    @ApiModelProperty("部门负责人名称")
    @Column("leader_name")
    private String leaderName;

    /**
     * 部门负责人id
     */
    @ApiModelProperty("部门负责人id")
    @Column("leader_id")
    private Long leaderId;

    /**
     * 部门负责人工号
     */
    @ApiModelProperty("部门负责人工号")
    @Column("leader_no")
    private String leaderNo;

    @ApiModelProperty("联系信息")
    @Column("connect_info")
    private String connectInfo;
}
