package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.system.infrastructure.persistence.tenant.TenantPackageEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 租户套餐 Mapper 接口
 *
 * @author stanley
 */
@Mapper
public interface TenantPackageMapper extends BaseMapper<TenantPackageEntity> {}
