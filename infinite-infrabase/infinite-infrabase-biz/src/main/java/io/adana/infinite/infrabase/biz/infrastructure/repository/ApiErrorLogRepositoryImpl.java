package io.adana.infinite.infrabase.biz.infrastructure.repository;

import io.adana.infinite.framework.common.context.TenantContextHolder;
import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.web.utils.TenantUtils;
import io.adana.infinite.infrabase.api.domain.enums.ApiErrorLogProcessStatusEnum;
import io.adana.infinite.infrabase.biz.common.exception.ApiErrorLogException;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.ApiErrorLog;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.ErrorLogId;
import io.adana.infinite.infrabase.biz.domain.repository.ApiErrorLogRepository;
import io.adana.infinite.infrabase.biz.infrastructure.converter.ApiErrorLogConverter;
import io.adana.infinite.infrabase.biz.infrastructure.mapper.ApiErrorLogMapper;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.ApiErrorLogEntity;
import java.time.LocalDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-08-11 10:17
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class ApiErrorLogRepositoryImpl implements ApiErrorLogRepository {

    private final ApiErrorLogMapper apiErrorLogMapper;

    private final ApiErrorLogConverter apiErrorLogConverter;

    @Override
    public Long save(ApiErrorLog apiErrorLog) {
        ApiErrorLogEntity entity = apiErrorLogConverter.toEntity(apiErrorLog);
        try {
            if (TenantContextHolder.getTenantId() != null) {
                apiErrorLogMapper.insert(entity);
            } else {
                // 极端情况下，上下文中没有租户时，此时忽略租户上下文，避免插入失败！
                TenantUtils.executeIgnore(() -> apiErrorLogMapper.insert(entity));
            }
        } catch (Exception ex) {
            log.error("[createApiErrorLog][记录时({}) 发生异常]", apiErrorLog, ex);
        }
        apiErrorLog.assignId(new ErrorLogId(entity.getId()));
        return entity.getId();
    }

    @Override
    public Optional<ApiErrorLog> getApiErrorLog(Long id) {
        ApiErrorLogEntity entity = apiErrorLogMapper.selectOneById(id);
        return Optional.ofNullable(entity).map(apiErrorLogConverter::toDomain);
    }

    @Override
    public void updateApiErrorLogProcess(Long id, Integer processStatus, Long processUserId) {
        ApiErrorLogEntity errorLog = apiErrorLogMapper.selectOneById(id);
        Asserts.error(errorLog == null, ApiErrorLogException.API_ERROR_LOG_NOT_FOUND);
        Asserts.success(
                ApiErrorLogProcessStatusEnum.INIT.getStatus().equals(errorLog.getProcessStatus()),
                ApiErrorLogException.API_ERROR_LOG_PROCESSED);

        ApiErrorLogEntity entity = new ApiErrorLogEntity();
        entity.setId(id);
        entity.setProcessStatus(processStatus)
                .setProcessUserId(processUserId)
                .setProcessTime(LocalDateTime.now());
        // 标记处理
        apiErrorLogMapper.update(entity);
    }

    @Override
    public Integer deleteErrorLog(Integer exceedDay, Integer deleteLimit) {
        int count = 0;
        LocalDateTime expireDate = LocalDateTime.now().minusDays(exceedDay);
        for (int i = 0; i < Short.MAX_VALUE; i++) {
            int deleteCount = apiErrorLogMapper.deleteByCreateTimeLt(expireDate, deleteLimit);
            count += deleteCount;
            if (deleteCount < deleteLimit) {
                break;
            }
        }
        return count;
    }
}
