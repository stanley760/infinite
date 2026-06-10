package io.adana.infinite.system.domain.po;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.web.domain.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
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
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_user", schema = "infinite")
@Schema(description = "用户记录表")
public class UserEntity extends BaseEntity<UserEntity> {

    @Schema(description = "用户编号")
    @Column("user_no")
    private String userNo;

    /**
     * user_name
     */
    @Schema(description = "用户真实名")
    @Column("user_name")
    private String userName;

    /**
     * nick_name[note: the standard name is a nickName in this system.]
     */
    @Schema(description = "用户昵称")
    @Column("nick_name")
    private String nickName;

    /**
     * password
     */
    @Schema(description = "密码")
    @Column("password")
    private String password;

    /**
     * gender: 0 -----> male
     * 1 -----> female
     */
    @Schema(description = "用户性别")
    @Column("gender")
    private Integer gender;

    /**
     * head portrait
     */
    @Schema(description = "头像")
    @Column("avatar")
    private String avatar;

    /**
     * the time when login in the system.
     */
    @Schema(description = "最近登录时间")
    @Column(value = "last_login_time")
    private LocalDateTime lastLoginTime;

    /**
     * user_status
     * 0 ----> disabled
     * 1 ----> enabled
     * 2 ----> locked
     */
    @Schema(description = "用户状态")
    @Column("status")
    private Integer status;

    /**
     * get the ip address when login out.
     */
    @Schema(description = "ip地址")
    @Column("ip_address")
    private String ipAddress;

    /**
     * e-mail
     */
    @Schema(description = "电子邮箱")
    @Column("email")
    private String email;
    /**
     * tel-phone number.
     */
    @Schema(description = "电话号码")
    @Column("telephone")
    private String telPhone;

    /**
     * Address
     */
    @Schema(description = "详细地址")
    @Column("detail_address")
    private String detailAddress;

    /**
     * 角色列表（非数据库字段，通过 t_user_role 关联表管理）
     */
    @Column(ignore = true)
    private List<Long> roleIds;

    /**
     * the user located the department.
     * the relationship is the one with the one.
     * （非数据库字段，通过 t_user_dept 关联表管理）
     */
    @Column(ignore = true)
    private Long deptId;
}
