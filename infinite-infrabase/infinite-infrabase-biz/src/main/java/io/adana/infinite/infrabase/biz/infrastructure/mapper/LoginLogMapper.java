package io.adana.infinite.infrabase.biz.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.LoginLogEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 登录日志 Mapper
 *
 * @author stanley
 */
@Mapper
public interface LoginLogMapper extends BaseMapper<LoginLogEntity> {}
