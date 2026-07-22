package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.system.infrastructure.persistence.po.PostEntity;
import org.apache.ibatis.annotations.Mapper;

/** 岗位 Mapper 接口 */
@Mapper
public interface PostMapper extends BaseMapper<PostEntity> {}
