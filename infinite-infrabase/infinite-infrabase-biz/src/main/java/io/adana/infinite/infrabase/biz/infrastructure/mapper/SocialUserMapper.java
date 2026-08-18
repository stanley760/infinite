package io.adana.infinite.infrabase.biz.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.SocialUserEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 社交用户 Mapper
 *
 * @author stanley
 */
@Mapper
public interface SocialUserMapper extends BaseMapper<SocialUserEntity> {}
