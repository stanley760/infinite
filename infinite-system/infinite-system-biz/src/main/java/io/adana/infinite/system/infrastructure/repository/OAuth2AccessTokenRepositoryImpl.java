package io.adana.infinite.system.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.framework.common.utils.collection.CollectionOptional;
import io.adana.infinite.system.domain.model.aggregate.OAuth2AccessToken;
import io.adana.infinite.system.domain.model.valueobject.OAuth2AccessTokenId;
import io.adana.infinite.system.domain.repository.OAuth2AccessTokenRepository;
import io.adana.infinite.system.infrastructure.converter.OAuth2TokenConverter;
import io.adana.infinite.system.infrastructure.mapper.OAuth2AccessTokenMapper;
import io.adana.infinite.system.infrastructure.persistence.po.OAuth2AccessTokenEntity;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * OAuth2 访问令牌仓储实现
 *
 * @author stanley
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class OAuth2AccessTokenRepositoryImpl implements OAuth2AccessTokenRepository {

    private final OAuth2AccessTokenMapper oAuth2AccessTokenMapper;
    private final OAuth2TokenConverter converter;

    @Override
    public Boolean save(OAuth2AccessToken token) {
        OAuth2AccessTokenEntity entity = converter.toAccessTokenEntity(token);
        if (entity.getId() == null) {
            int insert = oAuth2AccessTokenMapper.insert(entity);
            if (insert > 0) {
                token.assignId(new OAuth2AccessTokenId(entity.getId()));
            }
            return insert > 0;
        }
        return oAuth2AccessTokenMapper.update(entity) > 0;
    }

    @Override
    public Optional<OAuth2AccessToken> findByAccessToken(String accessToken) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("access_token = ?", accessToken);
        OAuth2AccessTokenEntity entity = oAuth2AccessTokenMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(converter::toAccessToken);
    }

    @Override
    public List<OAuth2AccessToken> findByRefreshToken(String refreshToken) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("refresh_token = ?", refreshToken);
        List<OAuth2AccessTokenEntity> entities =
                oAuth2AccessTokenMapper.selectListByQuery(queryWrapper);
        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(converter::toAccessToken)
                .collect(Collectors.toList());
    }

    @Override
    public List<OAuth2AccessToken> findByUserIdAndUserType(Long userId, Integer userType) {
        QueryWrapper queryWrapper =
                QueryWrapper.create()
                        .where("user_id = ?", userId)
                        .and("user_type = ?", userType);
        List<OAuth2AccessTokenEntity> entities =
                oAuth2AccessTokenMapper.selectListByQuery(queryWrapper);
        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(converter::toAccessToken)
                .collect(Collectors.toList());
    }

    @Override
    public Boolean deleteByAccessToken(String accessToken) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("access_token = ?", accessToken);
        return oAuth2AccessTokenMapper.deleteByQuery(queryWrapper) > 0;
    }

    @Override
    public Boolean deleteById(Long id) {
        return oAuth2AccessTokenMapper.deleteById(id) > 0;
    }

    @Override
    public Boolean deleteByRefreshToken(String refreshToken) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("refresh_token = ?", refreshToken);
        return oAuth2AccessTokenMapper.deleteByQuery(queryWrapper) > 0;
    }

    @Override
    public Boolean deleteByUserIdAndUserType(Long userId, Integer userType) {
        QueryWrapper queryWrapper =
                QueryWrapper.create()
                        .where("user_id = ?", userId)
                        .and("user_type = ?", userType);
        return oAuth2AccessTokenMapper.deleteByQuery(queryWrapper) > 0;
    }
}
