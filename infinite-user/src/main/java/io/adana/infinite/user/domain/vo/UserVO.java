package io.adana.infinite.user.domain.vo;

import cn.org.atool.fluent.mybatis.base.crud.IQuery;
import io.adana.infinite.user.domain.po.UserPO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @author sakura
 * @version 1.1
 * @date 2021-02-08 11:00
 * @description UserVO
 * @Scope
 */
@Data
@ApiModel(value = "用户基本信息实体")
public class UserVO implements Serializable {


    private static final long serialVersionUID = -3891272406862850234L;
    @ApiModelProperty(value = "用户id")
    private Long id;

    @ApiModelProperty(value = "用户编号")
    private Long userNo;
    /**
     * user_name
     */
    @ApiModelProperty(value = "用户名称")
    private String userName;
    /**
     * nick_name
     */
    @NotBlank(message = "用户昵称不能为空")
    @ApiModelProperty(value = "用户昵称")
    private String nickName;
    /**
     * password
     */
    @NotBlank(message = "密码不能为空")
    @ApiModelProperty(value = "用户密码")
    private String password;
    /**
     * gender: 0 -----> male
     * 1 -----> female
     */
    @ApiModelProperty(value = "用户性别")
    private Integer gender;
    /**
     * head portrait
     */
    @ApiModelProperty(value = "头像")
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
    @ApiModelProperty(value = "用户邮箱地址")
    private String email;
    /**
     * tel-phone number.
     */
    @ApiModelProperty(value = "用户电话号码")
    private String telPhone;

    /**
     * Address
     */
    @ApiModelProperty(value = "详情地址")
    private String detailAddress;

}
