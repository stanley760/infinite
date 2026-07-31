package io.adana.infinite.infrabase.biz.infrastucture.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.ApiAccessLog;
import io.adana.infinite.infrabase.biz.infrastucture.persistence.po.ApiAccessLogEntity;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-08-01 0:07
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ApiAccessLogMapper extends BaseMapper<ApiAccessLogEntity> {


    @Mapping(source = "logId.value", target = "id")
    ApiAccessLogEntity toEntity(ApiAccessLog accessLog);
}
