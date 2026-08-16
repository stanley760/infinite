package io.adana.infinite.system.infrastructure.persistence.oauth2;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import com.mybatisflex.core.handler.JacksonTypeHandler;
import io.adana.infinite.framework.mybatisflex.domain.TenantBaseEntity;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * OAuth2 访问令牌实体
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_oauth2_access_token", schema = "infinite")
public class OAuth2AccessTokenEntity extends TenantBaseEntity<OAuth2AccessTokenEntity> {

    @Column("access_token")
    private String accessToken;

    @Column("refresh_token")
    private String refreshToken;

    @Column("user_id")
    private Long userId;

    @Column("user_type")
    private Integer userType;

    @Column(value = "user_info", typeHandler = JacksonTypeHandler.class)
    private Map<String, String> userInfo;

    @Column("client_id")
    private String clientId;

    @Column(value = "scopes", typeHandler = JacksonTypeHandler.class)
    private List<String> scopes;

    @Column("expires_time")
    private LocalDateTime expiresTime;
}
