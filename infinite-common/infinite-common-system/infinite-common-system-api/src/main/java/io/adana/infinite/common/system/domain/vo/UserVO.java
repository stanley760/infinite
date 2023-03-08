package io.adana.infinite.common.system.domain.vo;

import io.adana.infinite.common.dependencies.domain.po.BaseEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @author sakura
 * @description: 系统用户返回实体
 * @datetime 2022-12-08 17:25
 * @version: 1.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@ApiModel("查询用户详情返回实体")
public class UserVO extends BaseEntity<UserVO> implements Serializable {

    private static final long serialVersionUID = 7419964157052159471L;

    @ApiModelProperty(value = "用户编号")
    private String userNo;

    /**
     * user_name
     */
    @ApiModelProperty(value = "用户名称", example = "张三")
    private String userName;
    /**
     * nick_name
     */

    @ApiModelProperty(value = "用户昵称", required = true, example = "admin")
    private String nickName;

    /**
     * gender: 0 -----> male
     * 1 -----> female
     */
    @ApiModelProperty(value = "用户性别", example = "1", notes = "男：0, 女：1")
    private Integer gender;
    /**
     * head portrait
     */
    @ApiModelProperty(value = "头像", example = "http://io.adana.infinite/zhangsan.jpeg")
    private String avatar;

    /**
     * the time when login in the system.
     */
    @ApiModelProperty(value = "最近登录时间")
    private LocalDateTime lastLoginTime;

    /**
     * user_status
     * 0 ----> disabled
     * 1 ----> enabled
     * 2 ----> locked
     */
    @ApiModelProperty(value = "用户状态")
    private Integer status;

    /**
     * get the ip address when login out.
     */
    @ApiModelProperty(value = "ip地址")
    private String ipAddress;

    /**
     * e-mail
     */
    @ApiModelProperty(value = "用户邮箱地址", example = "zhangsan@qq.com")
    private String email;
    /**
     * tel-phone number.
     */
    @ApiModelProperty(value = "手机号码", example = "15210345672")
    private String telPhone;

    /**
     * Address
     */
    @ApiModelProperty(value = "详情地址", example = "广东省广州市天河区180幢1单元1001号")
    private String detailAddress;

    /**
     * the user located the department.
     * the relationship is the one with the one.
     */
    @ApiModelProperty(value = "部门id", example = "121312131231")
    private Long deptId;

    @ApiModelProperty(value = "部门编号", example = "D5251321")
    private String deptNo;

    @ApiModelProperty(value = "部门名称", example = "研发部")
    private String deptName;
}
