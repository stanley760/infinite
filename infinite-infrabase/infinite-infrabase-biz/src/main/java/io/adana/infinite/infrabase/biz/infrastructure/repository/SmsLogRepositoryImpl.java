package io.adana.infinite.infrabase.biz.infrastructure.repository;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsLog;
import io.adana.infinite.infrabase.biz.domain.repository.SmsLogRepository;
import io.adana.infinite.infrabase.biz.infrastructure.converter.SmsLogConverter;
import io.adana.infinite.infrabase.biz.infrastructure.mapper.SmsLogMapper;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.SmsLogEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 短信发送日志仓储实现
 *
 * @author stanley
 */
@Repository
@RequiredArgsConstructor
public class SmsLogRepositoryImpl implements SmsLogRepository {

    private final SmsLogMapper smsLogMapper;
    private final SmsLogConverter smsLogConverter;

    @Override
    public boolean save(SmsLog log) {
        SmsLogEntity entity = smsLogConverter.toEntity(log);
        boolean result = smsLogMapper.insert(entity) > 0;
        log.assignId(entity.getId());
        return result;
    }

    @Override
    public Page<SmsLog> page(QueryWrapper queryWrapper, int pageNumber, int pageSize) {
        Page<SmsLogEntity> page = smsLogMapper.paginate(pageNumber, pageSize, queryWrapper);
        Page<SmsLog> result = new Page<>();
        result.setPageNumber(page.getPageNumber());
        result.setPageSize(page.getPageSize());
        result.setTotalRow(page.getTotalRow());
        result.setRecords(page.getRecords().stream().map(smsLogConverter::toDomain).toList());
        return result;
    }
}
