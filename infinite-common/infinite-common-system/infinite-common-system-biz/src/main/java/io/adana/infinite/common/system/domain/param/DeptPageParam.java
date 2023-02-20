package io.adana.infinite.common.system.domain.param;

import io.adana.infinite.common.dependencies.domain.po.Page;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author sakura
 * @description: 部门分页传入参数
 * @datetime 2022-12-06 17:50
 * @version: 1.0
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public class DeptPageParam extends Page implements Serializable {

    private static final long serialVersionUID = -4940697674048274449L;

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

    @ApiModelProperty("部门状态")
    private Integer status;
}
