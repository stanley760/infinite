package io.adana.infinite.infrabase.biz.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.infrabase.api.domain.dto.query.ApiAccessLogPageQuery;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.ApiAccessLogEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-08-01 0:07
 */
@Mapper
public interface ApiAccessLogMapper extends BaseMapper<ApiAccessLogEntity> {

    default Page<ApiAccessLogEntity> findPage(ApiAccessLogPageQuery query) {
        Page<ApiAccessLogEntity> page = new Page<>(query.getPage(), query.getSize());
        QueryWrapper wrapper = QueryWrapper.create();
        if (query.getUserId() != null) {
            wrapper.eq("user_id", query.getUserId());
        }
        if (query.getUserType() != null) {
            wrapper.eq("user_type", query.getUserType());
        }
        if (query.getApplicationName() != null && !query.getApplicationName().trim().isEmpty()) {
            wrapper.eq("application_name", query.getApplicationName());
        }
        if (query.getRequestUrl() != null && !query.getRequestUrl().trim().isEmpty()) {
            wrapper.like("request_url", query.getRequestUrl());
        }
        if (query.getBeginTime() != null && query.getBeginTime().length > 1) {
            wrapper.between("create_time", query.getBeginTime()[0], query.getBeginTime()[1]);
        }
        if (query.getDuration() != null) {
            wrapper.ge("duration", query.getDuration());
        }
        if (query.getResultCode() != null) {
            wrapper.eq("result_code", query.getResultCode());
        }
        wrapper.orderBy("id", false);
        return this.paginate(page, wrapper);
    }
}
