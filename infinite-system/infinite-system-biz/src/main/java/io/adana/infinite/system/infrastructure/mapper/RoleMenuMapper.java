package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.system.infrastructure.persistence.role.RoleMenuEntity;
import org.apache.ibatis.annotations.Mapper;

/** 角色菜单关联 Mapper 接口 */
@Mapper
public interface RoleMenuMapper extends BaseMapper<RoleMenuEntity> {}
