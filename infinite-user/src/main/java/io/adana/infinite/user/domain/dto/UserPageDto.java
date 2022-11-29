package io.adana.infinite.user.domain.dto;


import com.baomidou.mybatisplus.annotation.TableField;
import io.adana.infinite.common.web.domain.po.Page;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * @author ywb
 * @description: 用户分页查询传入参数
 * @datetime 2022-11-29 17:07
 * @version: 1.0
 */
@Data
@EqualsAndHashCode(callSuper = false)
@ApiModel("用户分页查询参数实体")
public class UserPageDto extends Page implements Serializable {

    private static final long serialVersionUID = 8248409541063730704L;

    @ApiModelProperty(value = "用户编号")
    private String userNo;

    /**
     * user_name
     */
    @ApiModelProperty(value = "用户真实名")
    private String userName;

    /**
     * nick_name[note: the standard name is a nickName in this system.]
     */
    @ApiModelProperty(value = "用户昵称")
    private String nickName;

    /**
     * e-mail
     */
    @ApiModelProperty(value = "电子邮箱")
    @TableField("email")
    private String email;
    /**
     * tel-phone number.
     */
    @ApiModelProperty(value = "电话号码")
    @TableField("telephone")
    private String telPhone;
}
