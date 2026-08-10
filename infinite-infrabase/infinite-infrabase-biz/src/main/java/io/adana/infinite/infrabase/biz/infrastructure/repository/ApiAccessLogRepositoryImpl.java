package io.adana.infinite.infrabase.biz.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.ApiAccessLog;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.AccessLogId;
import io.adana.infinite.infrabase.biz.domain.repository.ApiAccessLogRepository;
import io.adana.infinite.infrabase.biz.infrastructure.converter.ApiAccessLogConverter;
import io.adana.infinite.infrabase.biz.infrastructure.mapper.ApiAccessLogMapper;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.ApiAccessLogEntity;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * API 访问日志仓储实现
 *
 * <p>负责领域模型（聚合根）与持久化对象（Entity）之间的转换和持久化操作。
 *
 * @author stanley
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class ApiAccessLogRepositoryImpl implements ApiAccessLogRepository {

    private final ApiAccessLogMapper apiAccessLogMapper;
    private final ApiAccessLogConverter apiAccessLogConverter;

    @Override
    public Long save(ApiAccessLog accessLog) {
        ApiAccessLogEntity entity = apiAccessLogConverter.toEntity(accessLog);
        apiAccessLogMapper.insert(entity);
        accessLog.assignId(new AccessLogId(entity.getId()));
        return entity.getId();
    }

    @Override
    public Optional<ApiAccessLog> findById(AccessLogId id) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("id = ?", id.getValue());
        ApiAccessLogEntity entity = apiAccessLogMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(this::toApiAccesslog);
    }

    @Override
    public Boolean delete(ApiAccessLog apiLog) {
        ApiAccessLogEntity entity = apiAccessLogConverter.toEntity(apiLog);

        return apiAccessLogMapper.deleteById(entity) > 0;
    }

    @Override
    public Boolean deleteByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return false;
        return apiAccessLogMapper.deleteBatchByIds(ids) > 0;
    }

    private ApiAccessLog toApiAccesslog(ApiAccessLogEntity entity) {
        ApiAccessLog apiAccessLog = apiAccessLogConverter.toDomain(entity);
        if (apiAccessLog != null) {
            apiAccessLog.clearDomainEvents();
        }
        return apiAccessLog;
    }
}
