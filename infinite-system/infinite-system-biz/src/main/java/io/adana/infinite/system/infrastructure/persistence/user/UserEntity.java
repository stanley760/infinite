package io.adana.infinite.system.infrastructure.persistence.user;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import com.mybatisflex.core.handler.JacksonTypeHandler;
import io.adana.infinite.framework.mybatisflex.domain.TenantBaseEntity;
import java.time.LocalDateTime;
import java.util.Set;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 用户实体
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_sys_user", schema = "infinite")
public class UserEntity extends TenantBaseEntity<UserEntity> {

    @Column("username")
    private String username;

    @Column("password")
    private String password;

    @Column("nickname")
    private String nickname;

    @Column("remark")
    private String remark;

    @Column("dept_id")
    private Long deptId;

    @Column(value = "post_ids", typeHandler = JacksonTypeHandler.class)
    private Set<Long> postIds;

    @Column("email")
    private String email;

    @Column("mobile")
    private String mobile;

    @Column("sex")
    private Integer sex;

    @Column("avatar")
    private String avatar;

    @Column("status")
    private Integer status;

    @Column("login_ip")
    private String loginIp;

    @Column("login_date")
    private LocalDateTime loginDate;

    /** 令牌版本号（JWT ver claim 的吊销锚点） */
    @Column("token_version")
    private Long tokenVersion;

    /** 角色ID列表（非数据库字段，从关联表加载） */
    @Column(ignore = true)
    private Set<Long> roleIds;
}
