package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.system.infrastructure.persistence.oauth2.OAuth2AccessTokenEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * OAuth2 访问令牌 Mapper
 *
 * @author stanley
 */
@Mapper
public interface OAuth2AccessTokenMapper extends BaseMapper<OAuth2AccessTokenEntity> {}
