package io.adana.infinite.security.domain.params;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * @author sakura
 */
@Data
@ApiModel("用户登陆传入参数实体")
public class UserLoginParam implements Serializable {

    private static final long serialVersionUID = 8941586787089049196L;

    @ApiModelProperty("用户昵称")
    @NotBlank(message = "用户名称输入不能为空")
    private String username;

    @ApiModelProperty("用户密码")
    @NotBlank(message = "用户密码输入不能为空")
    private String password;

}
