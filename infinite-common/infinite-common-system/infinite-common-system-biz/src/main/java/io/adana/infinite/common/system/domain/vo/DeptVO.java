package io.adana.infinite.common.system.domain.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * @author ywb
 * @description: 部门返回信息
 * @datetime 2022-12-06 15:54
 * @version: 1.0
 */
@Data
@ApiModel(value = "部门返回实体对象")
public class DeptVO implements Serializable {

    private static final long serialVersionUID = 4091651674635772318L;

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


    @ApiModelProperty("祖级部门id")
    private String ancestors;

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
     * 排序
     */
    @ApiModelProperty("排序")
    private Integer sortNum;

    /**
     * 部门负责人名称
     */
    @ApiModelProperty("部门负责人名称")
    private String leaderName;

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

    @ApiModelProperty("联系信息")
    private String connectInfo;
}
