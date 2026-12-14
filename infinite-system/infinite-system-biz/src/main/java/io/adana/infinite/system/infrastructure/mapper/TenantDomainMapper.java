package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.system.infrastructure.persistence.tenant.TenantDomainEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 租户域名 Mapper
 *
 * @author stanley
 */
@Mapper
public interface TenantDomainMapper extends BaseMapper<TenantDomainEntity> {}
