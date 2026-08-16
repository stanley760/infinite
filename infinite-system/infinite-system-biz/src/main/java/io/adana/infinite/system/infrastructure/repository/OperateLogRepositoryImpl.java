package io.adana.infinite.system.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.domain.model.aggregate.OperateLog;
import io.adana.infinite.system.domain.model.valueobject.OperateLogId;
import io.adana.infinite.system.domain.repository.OperateLogRepository;
import io.adana.infinite.system.infrastructure.converter.OperateLogConverter;
import io.adana.infinite.system.infrastructure.mapper.logger.OperateLogMapper;
import io.adana.infinite.system.infrastructure.persistence.logger.OperateLogEntity;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-07-30 9:46
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class OperateLogRepositoryImpl implements OperateLogRepository {

    private final OperateLogMapper operateLogMapper;

    private final OperateLogConverter converter;

    @Override
    public Boolean save(OperateLog log) {
        OperateLogEntity entity = converter.toEntity(log);
        int insert = operateLogMapper.insert(entity);
        log.assignId(new OperateLogId(entity.getId()));
        return insert > 0;
    }

    @Override
    public Optional<OperateLog> findById(OperateLogId logId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("id = ?", logId.getValue());
        OperateLogEntity entity = operateLogMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(this::toOperateLog);
    }

    private OperateLog toOperateLog(OperateLogEntity entity) {
        OperateLog log = converter.toDomain(entity);
        if (log != null) {
            log.clearDomainEvents();
        }
        return log;
    }
}
