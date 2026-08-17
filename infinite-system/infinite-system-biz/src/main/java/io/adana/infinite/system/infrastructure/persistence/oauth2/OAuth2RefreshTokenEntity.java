package io.adana.infinite.system.infrastructure.persistence.oauth2;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import com.mybatisflex.core.handler.JacksonTypeHandler;
import io.adana.infinite.framework.mybatisflex.domain.TenantBaseEntity;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * OAuth2 刷新令牌实体
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_oauth2_refresh_token", schema = "infinite")
public class OAuth2RefreshTokenEntity extends TenantBaseEntity<OAuth2RefreshTokenEntity> {

    @Column("refresh_token")
    private String refreshToken;

    @Column("user_id")
    private Long userId;

    @Column("user_type")
    private Integer userType;

    @Column("client_id")
    private String clientId;

    @Column(value = "scopes", typeHandler = JacksonTypeHandler.class)
    private List<String> scopes;

    @Column("expires_time")
    private LocalDateTime expiresTime;

    /** 令牌族 ID（同一登录会话历次轮换共享） */
    @Column("family_id")
    private String familyId;

    /** 是否已轮换（重用检测：再次使用即判定泄露） */
    @Column("rotated")
    private Boolean rotated;
}
