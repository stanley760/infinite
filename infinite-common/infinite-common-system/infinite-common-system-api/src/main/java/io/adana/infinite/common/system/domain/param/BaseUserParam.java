package io.adana.infinite.common.system.domain.param;

import io.adana.infinite.common.web.annotation.Mobile;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.io.Serializable;

/**
 * @author sakura
 * @version 1.1
 * @date 2021-02-08 11:00
 * @description UserVO
 * @Scope
 */
@Data
public class BaseUserParam implements Serializable {


    private static final long serialVersionUID = -3891272406862850234L;

    @ApiModelProperty(value = "用户编号", example = "N525")
    private String userNo;
    /**
     * user_name
     */
    @ApiModelProperty(value = "用户名称", example = "张三")
    @Size(min = 2, max = 32, message = "用户真实名称长度为2-32个字符")
    private String userName;
    /**
     * nick_name
     */

    @NotBlank(message = "用户昵称不能为空")
    @Size(max = 30, message = "用户昵称命名长度不能超出30个字符")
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
     * e-mail
     */
    @ApiModelProperty(value = "用户邮箱地址", example = "zhangsan@qq.com")
    @Email(message = "邮箱格式不正确")
    @Size(max = 50, message = "邮箱长度不能超过 50 个字符")
    private String email;
    /**
     * tel-phone number.
     */
    @ApiModelProperty(value = "手机号码", example = "15210345672")
    @Mobile(message = "输入正确手机号码")
    private String telPhone;

    /**
     * Address
     */
    @ApiModelProperty(value = "详情地址", example = "广东省广州市天河区180幢1单元1001号")
    private String detailAddress;

}
