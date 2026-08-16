package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.system.infrastructure.persistence.oauth2.OAuth2RefreshTokenEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * OAuth2 刷新令牌 Mapper
 *
 * @author stanley
 */
@Mapper
public interface OAuth2RefreshTokenMapper extends BaseMapper<OAuth2RefreshTokenEntity> {}
