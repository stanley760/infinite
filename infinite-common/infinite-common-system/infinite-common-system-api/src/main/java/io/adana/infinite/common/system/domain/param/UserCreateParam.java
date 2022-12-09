package io.adana.infinite.common.system.domain.param;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.NotEmpty;

/**
 * @author sakura
 * @description: 创建新用户传入实体
 * @datetime 2022-12-08 10:52
 * @version: 1.0
 */
@ApiModel("系统管理 --- 创建用户传入参数")
@Data
@EqualsAndHashCode(callSuper = true)
public class UserCreateParam extends BaseUserParam {

    @ApiModelProperty(value = "密码", required = true, example = "root123")
    @NotEmpty(message = "密码不能为空")
    @Length(min = 6, max = 30, message = "密码长度必须为6位数以上")
    private String password;
}
