package io.adana.infinite.infrabase.biz.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.SmsTemplateEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * SmsTemplate Mapper
 *
 * @author stanley
 */
@Mapper
public interface SmsTemplateMapper extends BaseMapper<SmsTemplateEntity> {}
