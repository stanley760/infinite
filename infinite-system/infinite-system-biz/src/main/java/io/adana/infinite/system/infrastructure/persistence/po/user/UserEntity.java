package io.adana.infinite.system.infrastructure.persistence.po.user;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import com.mybatisflex.core.handler.JacksonTypeHandler;
import io.adana.infinite.framework.web.domain.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @author simon
 * @date 2020/8/6 10:59
 * @description system-user
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_sys_user", schema = "infinite")
@Schema(description = "用户记录表")
public class UserEntity extends BaseEntity<UserEntity> {

    @Schema(description = "用户编号")
    @Column("user_no")
    private String userNo;

    /** user_name */
    @Schema(description = "用户真实名")
    @Column("user_name")
    private String userName;

    /** nick_name[note: the standard name is a nickName in this system.] */
    @Schema(description = "用户昵称")
    @Column("nick_name")
    private String nickName;

    /** password */
    @Schema(description = "密码")
    @Column("password")
    private String password;

    /** gender: 0 -----> male 1 -----> female */
    @Schema(description = "用户性别")
    @Column("gender")
    private Integer gender;

    /** head portrait */
    @Schema(description = "头像")
    @Column("avatar")
    private String avatar;

    /** the time when login in the system. */
    @Schema(description = "最近登录时间")
    @Column(value = "last_login_time")
    private LocalDateTime lastLoginTime;

    /** user_status 0: disabled; 1:enabled;  2:locked */
    @Schema(description = "用户状态")
    @Column("status")
    private Integer status;

    /** get the ip address when login out. */
    @Schema(description = "ip地址")
    @Column("login_ip")
    private String loginIp;

    /** e-mail */
    @Schema(description = "电子邮箱")
    @Column("email")
    private String email;

    /** tel-phone number. */
    @Schema(description = "电话号码")
    @Column("mobile")
    private String mobile;

    /** Address */
    @Schema(description = "详细地址")
    @Column("detail_address")
    private String detailAddress;

    /**
     * the user located the department. the relationship is the one with the one. （非数据库字段，通过
     * t_user_dept 关联表管理）
     */
    @Schema(description = "部门id")
    @Column("dept_id")
    private Long deptId;

    @Schema(description = "岗位编号列表")
    @Column(typeHandler = JacksonTypeHandler.class)
    private Set<Long> postIds;

    /** 角色ID列表（非数据库字段，从关联表加载） */
    @Column(ignore = true)
    private List<Long> roleIds;
}
