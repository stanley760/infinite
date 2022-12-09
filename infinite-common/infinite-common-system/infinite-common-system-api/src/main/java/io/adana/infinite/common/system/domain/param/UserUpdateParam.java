package io.adana.infinite.common.system.domain.param;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotNull;

/**
 * @author sakura
 * @description: 更新用户信息传入实体
 * @datetime 2022-12-08 15:01
 * @version: 1.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("系统管理 --- 更新用户传入参数")
public class UserUpdateParam extends BaseUserParam {

    @ApiModelProperty(value = "用户id", required = true, example = "2468579031021")
    @NotNull(message = "用户id不能为空")
    private Long id;
}
