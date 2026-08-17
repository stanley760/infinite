package io.adana.infinite.system.infrastructure.converter;

import io.adana.infinite.system.domain.model.aggregate.OAuth2Client;
import io.adana.infinite.system.domain.model.aggregate.OAuth2RefreshToken;
import io.adana.infinite.system.domain.model.valueobject.OAuth2RefreshTokenId;
import io.adana.infinite.system.infrastructure.persistence.oauth2.OAuth2ClientEntity;
import io.adana.infinite.system.infrastructure.persistence.oauth2.OAuth2RefreshTokenEntity;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * OAuth2 令牌转换器
 *
 * <p>access token 已 JWT 化（无状态，不落库），仅剩 refresh token 与 client 的持久化映射。 toEntity 使用 MapStruct
 * 自动映射；toDomain 保留手动实现（需要静态工厂方法 + clearDomainEvents）。
 *
 * @author stanley
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface OAuth2TokenConverter {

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
                        entity.getTenantId(),
                        entity.getFamilyId());
        if (entity.getId() != null) {
            token.assignId(new OAuth2RefreshTokenId(entity.getId()));
        }
        token.setTenantId(entity.getTenantId());
        token.setRotated(Boolean.TRUE.equals(entity.getRotated()));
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
