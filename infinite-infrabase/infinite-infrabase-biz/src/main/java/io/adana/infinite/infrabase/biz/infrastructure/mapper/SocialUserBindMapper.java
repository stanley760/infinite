package io.adana.infinite.infrabase.biz.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.SocialUserBindEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 社交用户绑定 Mapper
 *
 * @author stanley
 */
@Mapper
public interface SocialUserBindMapper extends BaseMapper<SocialUserBindEntity> {}
