package io.adana.infinite.common.system.domain.param;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * @author sakura
 * @description: 系统用户模糊查询传入参数
 * @datetime 2022-12-09 10:06
 * @version: 1.0
 */
@ApiModel("系统管理 --- 用户模糊查询传入参数")
@Data
public class UserFuzzyQueryParam implements Serializable {

    private static final long serialVersionUID = -7096592911176305118L;

    @ApiModelProperty(value = "用户编号", example = "N007")
    private String userNo;

    @ApiModelProperty(value = "用户真实姓名", example = "张三")
    private String userName;

    @ApiModelProperty(value = "用户昵称", example = "coco")
    private String nickName;

    @ApiModelProperty(value = "用户状态", example = "1")
    private Integer status;

    @ApiModelProperty(value = "手机号码", example = "13131312312")
    private String telPhone;

    @ApiModelProperty(value = "部门id", example = "98384394754323")
    private String deptId;

    @ApiModelProperty(value = "部门编号", example = "D1520917")
    private String deptNo;

    @ApiModelProperty(value = "部门名称", example = "研发部")
    private String deptName;
}
