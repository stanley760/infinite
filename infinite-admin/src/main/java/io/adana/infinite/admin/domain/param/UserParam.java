package io.adana.infinite.admin.domain.param;

import io.adana.infinite.common.web.annotation.Mobile;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import java.io.Serializable;

/**
 * @author sakura
 * @description: 创建新用户传入参数
 * @datetime 2023-01-16 10:03
 * @version: 1.0
 */
@ApiModel("系统管理 --- 创建用户传入参数")
@Data
public class UserParam implements Serializable {

    @ApiModelProperty(value = "用户名称")
    private String userName;

    @NotBlank(message = "用户昵称不能为空")
    @Size(max = 30, message = "用户昵称命名长度不能超出30个字符")
    @ApiModelProperty(value = "用户昵称", required = true, example = "admin")
    private  String nickName;


    @ApiModelProperty(value = "密码", required = true, example = "root123")
    @NotEmpty(message = "密码不能为空")
    @Length(min = 6, max = 30, message = "密码长度必须为6位数以上")
    private String password;

    @ApiModelProperty(value = "用户性别", example = "1", notes = "男：0, 女：1")
    private Integer gender;

    @ApiModelProperty(value = "头像", example = "http://io.adana.infinite/zhangsan.jpeg")
    private String avatar;

    @ApiModelProperty(value = "用户邮箱地址", example = "zhangsan@qq.com")
    @Email(message = "邮箱格式不正确")
    @Size(max = 50, message = "邮箱长度不能超过 50 个字符")
    private String email;

    @ApiModelProperty(value = "手机号码", example = "15210345672")
    @Mobile(message = "输入正确手机号码")
    private String telPhone;

    @ApiModelProperty(value = "详情地址", example = "广东省广州市天河区180幢1单元1001号")
    private String detailAddress;
}
