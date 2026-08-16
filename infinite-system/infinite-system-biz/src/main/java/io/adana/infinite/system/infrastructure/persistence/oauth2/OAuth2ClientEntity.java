package io.adana.infinite.system.infrastructure.persistence.oauth2;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import com.mybatisflex.core.handler.JacksonTypeHandler;
import io.adana.infinite.framework.mybatisflex.domain.BaseEntity;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * OAuth2 客户端实体
 *
 * <p>全局表，不区分租户。
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_oauth2_client", schema = "infinite")
public class OAuth2ClientEntity extends BaseEntity<OAuth2ClientEntity> {

    @Column("client_id")
    private String clientId;

    @Column("secret")
    private String secret;

    @Column("name")
    private String name;

    @Column("status")
    private Integer status;

    @Column("access_token_validity_seconds")
    private Integer accessTokenValiditySeconds;

    @Column("refresh_token_validity_seconds")
    private Integer refreshTokenValiditySeconds;

    @Column(value = "scopes", typeHandler = JacksonTypeHandler.class)
    private List<String> scopes;

    @Column(value = "authorized_grant_types", typeHandler = JacksonTypeHandler.class)
    private List<String> authorizedGrantTypes;
}
