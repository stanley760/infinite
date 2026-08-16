package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.system.infrastructure.persistence.oauth2.OAuth2ClientEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * OAuth2 客户端 Mapper
 *
 * @author stanley
 */
@Mapper
public interface OAuth2ClientMapper extends BaseMapper<OAuth2ClientEntity> {}
