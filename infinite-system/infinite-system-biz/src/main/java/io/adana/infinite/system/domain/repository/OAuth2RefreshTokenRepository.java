package io.adana.infinite.system.domain.repository;

import io.adana.infinite.system.domain.model.aggregate.OAuth2RefreshToken;
import java.util.Optional;

/**
 * OAuth2 刷新令牌仓储接口
 *
 * @author stanley
 */
public interface OAuth2RefreshTokenRepository {

    Boolean save(OAuth2RefreshToken refreshToken);

    Optional<OAuth2RefreshToken> findByRefreshToken(String refreshToken);

    Boolean deleteByRefreshToken(String refreshToken);

    Boolean deleteByUserIdAndUserType(Long userId, Integer userType);

    /** 删除整个令牌族（rotation 重用检测判定泄露时调用） */
    Boolean deleteByFamilyId(String familyId);
}
