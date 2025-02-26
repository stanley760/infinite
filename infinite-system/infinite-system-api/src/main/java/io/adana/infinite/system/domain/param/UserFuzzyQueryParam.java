package io.adana.infinite.system.domain.param;


import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * @author sakura
 * @description: 系统用户模糊查询传入参数
 * @datetime 2022-12-09 10:06
 * @version: 1.0
 */
@Schema(description = "系统管理 --- 用户模糊查询传入参数")
@Data
public class UserFuzzyQueryParam implements Serializable {

    private static final long serialVersionUID = -7096592911176305118L;

    @Schema(description = "用户编号", example = "N007")
    private String userNo;

    @Schema(description = "用户真实姓名", example = "张三")
    private String userName;

    @Schema(description = "用户昵称", example = "coco")
    private String nickName;

    @Schema(description = "用户状态", example = "1")
    private Integer status;

    @Schema(description = "手机号码", example = "13131312312")
    private String telPhone;

    @Schema(description = "部门id", example = "98384394754323")
    private String deptId;

    @Schema(description = "部门编号", example = "D1520917")
    private String deptNo;

    @Schema(description = "部门名称", example = "研发部")
    private String deptName;
}
