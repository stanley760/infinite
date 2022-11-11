package io.adana.infinite.user.domain.po;

import cn.org.atool.fluent.mybatis.annotation.FluentMybatis;
import cn.org.atool.fluent.mybatis.annotation.TableField;
import cn.org.atool.fluent.mybatis.annotation.TableId;
import cn.org.atool.fluent.mybatis.base.RichEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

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
@FluentMybatis(table = "t_user", schema = "infinite")
@ApiModel(description = "用户记录表")
public class UserEntity extends RichEntity implements UserDetails {

    @TableId
    private Long id;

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
    @TableField(value = "last_login_time", insert = "now()", update = "now()")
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
     * the dateTime which generated the creator operated the record.
     */
    @TableField(value = "create_time", insert = "now()")
    protected LocalDateTime createTime;

    /**
     * the identification of the creator.
     */
    @TableField("creator_id")
    protected Long creatorId;

    /**
     * the creator's name
     */
    @TableField("creator_name")
    protected String creatorName;

    /**
     * the dateTime which generated the updater update the record.
     */
    @TableField(value = "update_time", update = "now()")
    protected LocalDateTime updateTime;

    /**
     * the identification of the updater.
     */
    @TableField("updater_id")
    protected Long updaterId;

    /**
     * the updater's name
     */
    @TableField("updater_name")
    protected String updaterName;

    /**
     * the flag which represents that is deleted.
     */
    @TableField("del_flag")
    private Integer delFlag;


    private List<RoleEntity> roles;

    private Boolean credentialNonExpired;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        for (RoleEntity role : roles) {
            List<SimpleGrantedAuthority> rolesAuthorities = new ArrayList<>();
            List<PermissionEntity> permissions = role.getPermissions();
            for (PermissionEntity permission : permissions) {
                rolesAuthorities.add(new SimpleGrantedAuthority(permission.getName()));
            }
            authorities.addAll(rolesAuthorities);
        }
        return authorities;
    }

    public String getUserName() {
        return this.userName;
    }

    @Override
    public String getUsername() {
        return this.nickName;
    }

    @Override
    public boolean isAccountNonExpired() {
        return !Objects.equals(this.status, 0) && Objects.equals(this.getDelFlag(), 1);
    }

    @Override
    public boolean isAccountNonLocked() {
        return !Objects.equals(this.status, 2) && Objects.equals(this.getDelFlag(), 1);
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return Boolean.TRUE.equals(credentialNonExpired);
    }

    @Override
    public boolean isEnabled() {
        return Objects.equals(this.status, 1) && Objects.equals(this.getDelFlag(), 1);
    }

    @Override
    public final Class<UserEntity> entityClass() {
        return UserEntity.class;
    }
}
