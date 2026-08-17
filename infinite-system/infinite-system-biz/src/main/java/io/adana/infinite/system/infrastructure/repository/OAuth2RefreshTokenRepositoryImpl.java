package io.adana.infinite.system.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.domain.model.aggregate.OAuth2RefreshToken;
import io.adana.infinite.system.domain.model.valueobject.OAuth2RefreshTokenId;
import io.adana.infinite.system.domain.repository.OAuth2RefreshTokenRepository;
import io.adana.infinite.system.infrastructure.converter.OAuth2TokenConverter;
import io.adana.infinite.system.infrastructure.mapper.OAuth2RefreshTokenMapper;
import io.adana.infinite.system.infrastructure.persistence.oauth2.OAuth2RefreshTokenEntity;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * OAuth2 刷新令牌仓储实现
 *
 * @author stanley
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class OAuth2RefreshTokenRepositoryImpl implements OAuth2RefreshTokenRepository {

    private final OAuth2RefreshTokenMapper oAuth2RefreshTokenMapper;
    private final OAuth2TokenConverter converter;

    @Override
    public Boolean save(OAuth2RefreshToken token) {
        OAuth2RefreshTokenEntity entity = converter.toRefreshTokenEntity(token);
        if (entity.getId() == null) {
            int insert = oAuth2RefreshTokenMapper.insert(entity);
            if (insert > 0) {
                token.assignId(new OAuth2RefreshTokenId(entity.getId()));
            }
            return insert > 0;
        }
        return oAuth2RefreshTokenMapper.update(entity) > 0;
    }

    @Override
    public Optional<OAuth2RefreshToken> findByRefreshToken(String refreshToken) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("refresh_token = ?", refreshToken);
        OAuth2RefreshTokenEntity entity = oAuth2RefreshTokenMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(converter::toRefreshToken);
    }

    @Override
    public Boolean deleteByRefreshToken(String refreshToken) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("refresh_token = ?", refreshToken);
        return oAuth2RefreshTokenMapper.deleteByQuery(queryWrapper) > 0;
    }

    @Override
    public Boolean deleteByUserIdAndUserType(Long userId, Integer userType) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("user_id = ?", userId).and("user_type = ?", userType);
        return oAuth2RefreshTokenMapper.deleteByQuery(queryWrapper) > 0;
    }

    @Override
    public Boolean deleteByFamilyId(String familyId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("family_id = ?", familyId);
        return oAuth2RefreshTokenMapper.deleteByQuery(queryWrapper) > 0;
    }
}
