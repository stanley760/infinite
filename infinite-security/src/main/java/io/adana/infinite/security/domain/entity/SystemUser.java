package io.adana.infinite.security.domain.entity;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Objects;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import lombok.Data;

/**
 * @description the entity of user in system.
 * @author stanley
 * @date 2023/11/05 22:17
 * @version v1.0
 **/

@Data
public class SystemUser implements UserDetails {

    private Long id;

    private String userNo;

    /**
     * 用户名
     */
    private String nickName;

    /**
     * 密码
     */
    private String password;

    /**
     * 姓名
     */
    private String userName;

    /**
     * gender: 0 -----> male 1 -----> female
     */
    private Integer gender;

    /**
     * 手机
     */
    private String telPhone;

    private String email;

    /**
     * 头像地址
     */
    private String avatar;

    /**
     * the time when login in the system.
     */
    private LocalDateTime lastLoginTime;

    /**
     * 部门id
     */
    private Long deptId;

    /**
     * 描述
     */
    private String description;

    /**
     * user_status 0 ----> disabled 1 ----> enabled 2 ----> locked
     */
    private Integer status;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    private Long creatorId;

    private String creatorName;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    private Long updaterId;

    private String updaterName;

    /**
     * 删除标记（0:可用 1:已删除）
     */
    private Integer delFlag;

    private Boolean credentialNonExpired;

    /**
     * 角色集合
     */
    private Collection<GrantedAuthority> authorities;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return this.password;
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
