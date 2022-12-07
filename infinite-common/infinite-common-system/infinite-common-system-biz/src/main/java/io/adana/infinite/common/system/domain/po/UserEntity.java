package io.adana.infinite.common.system.domain.po;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.adana.infinite.common.web.domain.po.BaseEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author simon
 * @date 2020/8/6 10:59
 * @description <pre>
 *
 * </pre>
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName(value = "t_user", schema = "infinite")
@ApiModel(description = "用户记录表")
public class UserEntity extends BaseEntity<UserEntity> {

    @ApiModelProperty(value = "用户编号")
    @TableField("user_no")
    private String userNo;

    /**
     * user_name
     */
    @ApiModelProperty(value = "用户真实名")
    @TableField("user_name")
    private String userName;

    /**
     * nick_name[note: the standard name is a nickName in this system.]
     */
    @ApiModelProperty(value = "用户昵称")
    @TableField("nick_name")
    private String nickName;

    /**
     * password
     */
    @ApiModelProperty(value = "密码")
    @TableField("password")
    private String password;

    /**
     * gender: 0 -----> male
     * 1 -----> female
     */
    @ApiModelProperty(value = "用户性别")
    @TableField("gender")
    private Integer gender;

    /**
     * head portrait
     */
    @ApiModelProperty(value = "头像")
    @TableField("avatar")
    private String avatar;

    /**
     * the time when login in the system.
     */
    @ApiModelProperty(value = "最近登录时间")
    @TableField(value = "last_login_time")
    private LocalDateTime lastLoginTime;

    /**
     * user_status
     * 0 ----> disabled
     * 1 ----> enabled
     * 2 ----> locked
     */
    @ApiModelProperty(value = "用户状态")
    @TableField("status")
    private Integer status;

    /**
     * get the ip address when login out.
     */
    @ApiModelProperty(value = "ip地址")
    @TableField("ip_address")
    private String ipAddress;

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

    /**
     * Address
     */
    @ApiModelProperty(value = "详细地址")
    @TableField("detail_address")
    private String detailAddress;

    /**
     * 角色列表
     */
    @TableField("role_ids")
    private List<Long> roleIds;

    /**
     * the user located the department.
     * the relationship is the one with the one.
     */
    @TableField("dept_id")
    private Long deptId;
}
