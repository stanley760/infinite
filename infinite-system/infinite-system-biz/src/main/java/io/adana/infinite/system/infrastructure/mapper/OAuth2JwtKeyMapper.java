package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.system.infrastructure.persistence.oauth2.OAuth2JwtKeyEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * JWT 签名密钥 Mapper
 *
 * @author stanley
 */
@Mapper
public interface OAuth2JwtKeyMapper extends BaseMapper<OAuth2JwtKeyEntity> {}
