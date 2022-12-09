package io.adana.infinite.common.system.domain.param;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author ywb
 * @description: 部门查询传入参数
 * @datetime 2022-12-06 15:59
 * @version: 1.0
 */
@Getter
@Setter
@ApiModel(value = "查询部门传入实体")
public class DeptParam implements Serializable {

    private static final long serialVersionUID = -3014102647071179398L;

    @ApiModelProperty(value = "部门id")
    private Long id;

    /**
     * 父级部门id
     */
    @ApiModelProperty(value = "父级部门id", allowableValues = "一级部门为0")
    private Long parentId;

    /**
     * 父级部门名称
     */
    @ApiModelProperty("父级部门名称")
    private String parentName;

    /**
     * 部门名称
     */
    @ApiModelProperty("部门名称")
    private String deptName;

    /**
     * 部门编号
     */
    @ApiModelProperty("部门编号")
    private String deptNo;

    /**
     * 部门负责人id
     */
    @ApiModelProperty("部门负责人id")
    private Long leaderId;

    /**
     * 部门负责人工号
     */
    @ApiModelProperty("部门负责人工号")
    private String leaderNo;
}
