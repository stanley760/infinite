package io.adana.infinite.user.domain.bo;

import cn.org.atool.fluent.mybatis.annotation.TableField;
import cn.org.atool.fluent.mybatis.annotation.TableId;
import io.adana.infinite.user.domain.po.PermissionEntity;
import io.adana.infinite.user.domain.po.RoleEntity;
import io.adana.infinite.user.domain.vo.UserVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * @author ywb
 * @description: the entity for business
 * @datetime 2022-11-11 17:22
 * @version: 1.0
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class UserBO implements UserDetails {

    @TableId
    private Long id;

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
     * password
     */
    @ApiModelProperty(value = "密码")
    private String password;

    /**
     * gender: 0 -----> male
     * 1 -----> female
     */
    @ApiModelProperty(value = "用户性别")
    private Integer gender;

    /**
     * head portrait
     */
    @ApiModelProperty(value = "头像")
    private String avatar;

    /**
     * the time when login in the system.
     */
    @ApiModelProperty(value = "最近登录时间")
    private LocalDateTime lastLoginTime;

    /**
     * user_status
     * 0 ----> disabled
     * 1 ----> enabled
     * 2 ----> locked
     */
    @ApiModelProperty(value = "用户状态")
    private Integer status;

    /**
     * get the ip address when login out.
     */
    @ApiModelProperty(value = "ip地址")
    private String ipAddress;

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

    /**
     * Address
     */
    @ApiModelProperty(value = "详细地址")
    private String detailAddress;

    /**
     * the dateTime which generated the creator operated the record.
     */
    private LocalDateTime createTime;

    /**
     * the identification of the creator.
     */
    private Long creatorId;

    /**
     * the creator's name
     */
    private String creatorName;

    /**
     * the dateTime which generated the updater update the record.
     */
    private LocalDateTime updateTime;

    /**
     * the identification of the updater.
     */
    private Long updaterId;

    /**
     * the updater's name
     */
    private String updaterName;

    /**
     * the flag which represents that is deleted.
     */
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
}
