package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.system.infrastructure.persistence.tenant.TenantEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * @author stanley
 * @version 1.0
 * @description
 * @date 2026-07-23 17:06
 */
@Mapper
public interface TenantMapper extends BaseMapper<TenantEntity> {}
