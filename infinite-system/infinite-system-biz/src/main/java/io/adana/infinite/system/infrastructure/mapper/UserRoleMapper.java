package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.system.infrastructure.persistence.user.UserRoleEntity;
import org.apache.ibatis.annotations.Mapper;

/** 用户角色关联 Mapper 接口 */
@Mapper
public interface UserRoleMapper extends BaseMapper<UserRoleEntity> {}
