package io.adana.infinite.common.system.domain.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * @author sakura
 * @descprition
 * @function UserDto
 * @date 2022/7/17 23:54
 */
@Data
@ApiModel(value = "用户数据传输实体", description = "查询用户详情传入参数实体")
public class UserDto {

    @ApiModelProperty("用户id")
    private Long id;

    @ApiModelProperty("工号")
    private String userNo;
    /**
     * nick_name
     */
    @ApiModelProperty("用户昵称")
    private String nickName;

    /**
     * e-mail
     */
    @ApiModelProperty(value = "电子邮箱")
    private String email;

    /**
     * tel-phone number.
     */
    @ApiModelProperty(value = "电话号码")
    private String telPhone;
}
