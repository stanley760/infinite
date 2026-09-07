package io.adana.infinite.infrabase.biz.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.SmsChannelEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * SmsChannel Mapper
 *
 * @author stanley
 */
@Mapper
public interface SmsChannelMapper extends BaseMapper<SmsChannelEntity> {}
