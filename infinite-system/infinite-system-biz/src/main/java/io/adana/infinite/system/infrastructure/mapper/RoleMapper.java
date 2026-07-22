package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.system.infrastructure.persistence.po.RoleEntity;
import org.apache.ibatis.annotations.Mapper;

/** 角色 Mapper 接口 */
@Mapper
public interface RoleMapper extends BaseMapper<RoleEntity> {}
