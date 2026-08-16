package io.adana.infinite.system.infrastructure.converter;

import io.adana.infinite.framework.common.system.oauth2.dto.OAuth2AccessTokenCheckRespDTO;
import io.adana.infinite.system.domain.model.aggregate.OAuth2AccessToken;
import io.adana.infinite.system.domain.model.aggregate.OAuth2Client;
import io.adana.infinite.system.domain.model.aggregate.OAuth2RefreshToken;
import io.adana.infinite.system.infrastructure.persistence.oauth2.OAuth2AccessTokenEntity;
import io.adana.infinite.system.infrastructure.persistence.oauth2.OAuth2ClientEntity;
import io.adana.infinite.system.infrastructure.persistence.oauth2.OAuth2RefreshTokenEntity;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * OAuth2 令牌转换器
 *
 * <p>toEntity 使用 MapStruct 自动映射；toDomain 保留手动实现（需要静态工厂方法 + clearDomainEvents）。
 *
 * @author stanley
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface OAuth2TokenConverter {

    // ===== 访问令牌 =====

    @Mapping(source = "accessTokenId.value", target = "id")
    OAuth2AccessTokenEntity toAccessTokenEntity(OAuth2AccessToken token);

    /** 访问令牌领域模型 ← 持久化对象（手动实现：需 create() 工厂 + clearDomainEvents） */
    default OAuth2AccessToken toAccessToken(OAuth2AccessTokenEntity entity) {
        if (entity == null) {
            return null;
        }
        OAuth2AccessToken token =
                OAuth2AccessToken.create(
                        entity.getAccessToken(),
                        entity.getRefreshToken(),
                        entity.getUserId(),
                        entity.getUserType(),
                        entity.getUserInfo(),
                        entity.getClientId(),
                        entity.getScopes(),
                        entity.getExpiresTime(),
                        entity.getTenantId());
        if (entity.getId() != null) {
            token.assignId(
                    new io.adana.infinite.system.domain.model.valueobject.OAuth2AccessTokenId(
                            entity.getId()));
        }
        token.setTenantId(entity.getTenantId());
        token.clearDomainEvents();
        return token;
    }

    @Mapping(source = "accessTokenId.value", target = "id")
    OAuth2AccessTokenCheckRespDTO toCheckDTO(OAuth2AccessToken token);

    // ===== 刷新令牌 =====

    @Mapping(source = "refreshTokenId.value", target = "id")
    OAuth2RefreshTokenEntity toRefreshTokenEntity(OAuth2RefreshToken token);

    /** 刷新令牌领域模型 ← 持久化对象 */
    default OAuth2RefreshToken toRefreshToken(OAuth2RefreshTokenEntity entity) {
        if (entity == null) {
            return null;
        }
        OAuth2RefreshToken token =
                OAuth2RefreshToken.create(
                        entity.getRefreshToken(),
                        entity.getUserId(),
                        entity.getUserType(),
                        entity.getClientId(),
                        entity.getScopes(),
                        entity.getExpiresTime(),
                        entity.getTenantId());
        if (entity.getId() != null) {
            token.assignId(
                    new io.adana.infinite.system.domain.model.valueobject.OAuth2RefreshTokenId(
                            entity.getId()));
        }
        token.setTenantId(entity.getTenantId());
        token.clearDomainEvents();
        return token;
    }

    // ===== 客户端 =====

    /** 客户端领域模型 ← 持久化对象 */
    default OAuth2Client toClient(OAuth2ClientEntity entity) {
        if (entity == null) {
            return null;
        }
        OAuth2Client client = OAuth2Client.create(entity.getClientId(), entity.getName());
        client.setId(entity.getId());
        client.setSecret(entity.getSecret());
        client.setStatus(entity.getStatus());
        client.setAccessTokenValiditySeconds(entity.getAccessTokenValiditySeconds());
        client.setRefreshTokenValiditySeconds(entity.getRefreshTokenValiditySeconds());
        client.setScopes(emptyIfNull(entity.getScopes()));
        client.setAuthorizedGrantTypes(emptyIfNull(entity.getAuthorizedGrantTypes()));
        client.clearDomainEvents();
        return client;
    }

    private List<String> emptyIfNull(List<String> list) {
        return list != null ? list : List.of();
    }
}
