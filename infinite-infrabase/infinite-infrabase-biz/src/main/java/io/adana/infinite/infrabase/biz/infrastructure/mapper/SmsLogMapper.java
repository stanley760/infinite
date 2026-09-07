package io.adana.infinite.infrabase.biz.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.SmsLogEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * SmsLog Mapper
 *
 * @author stanley
 */
@Mapper
public interface SmsLogMapper extends BaseMapper<SmsLogEntity> {}
