package io.adana.infinite.common.system.domain.param;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;

/**
 * @author sakura
 * @description: 系统用户密码更新
 * @datetime 2022-12-08 15:20
 * @version: 1.0
 */
@ApiModel("系统管理 --- 用户密码修改")
@Data
public class UserPasswordUpdateParam {

    @ApiModelProperty(value = "用户id", required = true, example = "2468579031021")
    @NotBlank(message = "用户id")
    private Long id;

    @ApiModelProperty(value = "旧密码", required = true, example = "admin")
    @NotEmpty(message = "旧密码不能为空")
    @Length(min = 6, max = 30, message = "密码长度必须为6位数以上")
    private String originalPwd;

    @ApiModelProperty(value = "旧密码", required = true, example = "root123")
    @NotEmpty(message = "新密码不能为空")
    @Length(min = 6, max = 30, message = "密码长度必须为6位数以上")
    private String newPassword;
}
