package io.adana.infinite.infrabase.biz.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.infrabase.api.domain.dto.query.ApiErrorLogPageQuery;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.ApiErrorLogEntity;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-08-10 17:20
 */
@Mapper
public interface ApiErrorLogMapper extends BaseMapper<ApiErrorLogEntity> {

    /**
     * 获得 API 错误日志分页
     *
     * @param query 分页查询条件
     * @return API 错误日志分页
     */
    default Page<ApiErrorLogEntity> findPage(ApiErrorLogPageQuery query) {
        Page<ApiErrorLogEntity> page = new Page<>(query.getPage(), query.getSize());
        QueryWrapper wrapper = QueryWrapper.create();
        if (query.getUserId() != null) {
            wrapper.eq(ApiErrorLogEntity::getUserId, query.getUserId());
        }
        if (query.getUserType() != null) {
            wrapper.eq(ApiErrorLogEntity::getUserType, query.getUserType());
        }
        if (query.getApplicationName() != null && !query.getApplicationName().trim().isEmpty()) {
            wrapper.eq(ApiErrorLogEntity::getApplicationName, query.getApplicationName());
        }
        if (query.getRequestUrl() != null && !query.getRequestUrl().trim().isEmpty()) {
            wrapper.like(ApiErrorLogEntity::getRequestUrl, query.getRequestUrl());
        }
        if (query.getExceptionTime() != null && query.getExceptionTime().length > 1) {
            wrapper.between(
                    ApiErrorLogEntity::getExceptionTime,
                    query.getExceptionTime()[0],
                    query.getExceptionTime()[1]);
        }
        if (query.getProcessStatus() != null) {
            wrapper.ge(ApiErrorLogEntity::getProcessStatus, query.getProcessStatus());
        }

        wrapper.orderBy("id", false);
        return this.paginate(page, wrapper);
    }

    default Integer deleteByCreateTimeLt(LocalDateTime expireDate, Integer deleteLimit) {
        QueryWrapper wrapper =
                QueryWrapper.create()
                        .where(ApiErrorLogEntity::getCreateTime)
                        .lt(expireDate)
                        .limit(deleteLimit);
        return this.deleteByQuery(wrapper);
    }
}
