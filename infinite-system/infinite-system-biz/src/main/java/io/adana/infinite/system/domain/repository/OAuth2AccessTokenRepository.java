package io.adana.infinite.system.domain.repository;

import io.adana.infinite.system.domain.model.aggregate.OAuth2AccessToken;
import java.util.List;
import java.util.Optional;

/**
 * OAuth2 访问令牌仓储接口
 *
 * @author stanley
 */
public interface OAuth2AccessTokenRepository {

    Boolean save(OAuth2AccessToken accessToken);

    Optional<OAuth2AccessToken> findByAccessToken(String accessToken);

    List<OAuth2AccessToken> findByRefreshToken(String refreshToken);

    List<OAuth2AccessToken> findByUserIdAndUserType(Long userId, Integer userType);

    Boolean deleteByAccessToken(String accessToken);

    Boolean deleteById(Long id);

    Boolean deleteByRefreshToken(String refreshToken);

    Boolean deleteByUserIdAndUserType(Long userId, Integer userType);
}
