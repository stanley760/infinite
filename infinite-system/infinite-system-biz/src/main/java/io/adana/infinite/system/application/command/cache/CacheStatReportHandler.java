package io.adana.infinite.system.application.command.cache;

import io.adana.infinite.framework.common.system.cache.dto.CacheHeartbeatDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheInstanceInfoDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheInstanceRegisterDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheStatItemDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheStatReportDTO;
import io.adana.infinite.system.infrastructure.mapper.CacheInstanceMapper;
import io.adana.infinite.system.infrastructure.mapper.CacheStatMapper;
import io.adana.infinite.system.infrastructure.persistence.cache.CacheInstanceEntity;
import io.adana.infinite.system.infrastructure.persistence.cache.CacheStatEntity;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 缓存遥测数据接入处理器（注册 / 心跳 / 统计落库）。
 *
 * <p>遥测写入无业务不变量，参照查询处理器先例直接使用 Mapper，不建聚合。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CacheStatReportHandler {

    private final CacheInstanceMapper instanceMapper;
    private final CacheStatMapper statMapper;

    public Boolean handleRegister(CacheInstanceRegisterDTO dto) {
        upsertInstances(
                dto.getAppName(), dto.getInstanceId(), dto.getTenantId(), dto.getInstances());
        return true;
    }

    public Boolean handleHeartbeat(CacheHeartbeatDTO dto) {
        upsertInstances(
                dto.getAppName(), dto.getInstanceId(), dto.getTenantId(), dto.getInstances());
        return true;
    }

    public Boolean handleReport(CacheStatReportDTO dto) {
        if (dto.getStats() == null || dto.getStats().isEmpty()) {
            return true;
        }
        List<CacheStatEntity> entities = new ArrayList<>();
        for (CacheStatItemDTO item : dto.getStats()) {
            entities.add(toEntity(dto, item));
        }
        statMapper.insertBatch(entities);
        return true;
    }

    private void upsertInstances(
            String appName,
            String instanceId,
            Long tenantId,
            List<CacheInstanceInfoDTO> instances) {
        if (instances == null) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        for (CacheInstanceInfoDTO info : instances) {
            try {
                upsertOne(appName, instanceId, tenantId, info, now);
            } catch (Exception e) {
                // 并发 upsert 撞唯一键等场景：单条失败不影响整批
                log.warn(
                        "[cache-monitor] upsert instance fail: app={}, cache={}/{}",
                        appName,
                        info.getGroup(),
                        info.getCacheName(),
                        e);
            }
        }
    }

    private void upsertOne(
            String appName,
            String instanceId,
            Long tenantId,
            CacheInstanceInfoDTO info,
            LocalDateTime now) {
        CacheInstanceEntity existing =
                instanceMapper.findByUnique(
                        appName, instanceId, info.getGroup(), info.getCacheName());
        if (existing != null) {
            existing.setCacheType(info.getCacheType());
            existing.setClientType(info.getClientType());
            existing.setKeyPrefix(info.getKeyPrefix());
            existing.setExpireMs(info.getExpireAfterWriteMs());
            existing.setStatus(1);
            existing.setLastHeartbeat(now);
            instanceMapper.update(existing);
            return;
        }
        CacheInstanceEntity entity = new CacheInstanceEntity();
        entity.setAppName(appName);
        entity.setInstanceId(instanceId);
        entity.setTenantId(tenantId);
        entity.setGroupName(info.getGroup());
        entity.setCacheName(info.getCacheName());
        entity.setCacheType(info.getCacheType());
        entity.setClientType(info.getClientType());
        entity.setKeyPrefix(info.getKeyPrefix());
        entity.setExpireMs(info.getExpireAfterWriteMs());
        entity.setStatus(1);
        entity.setLastHeartbeat(now);
        try {
            instanceMapper.insert(entity);
        } catch (Exception e) {
            // 并发插入冲突时回退为更新
            CacheInstanceEntity raced =
                    instanceMapper.findByUnique(
                            appName, instanceId, info.getGroup(), info.getCacheName());
            if (raced != null) {
                raced.setStatus(1);
                raced.setLastHeartbeat(now);
                instanceMapper.update(raced);
            } else {
                throw e;
            }
        }
    }

    private CacheStatEntity toEntity(CacheStatReportDTO dto, CacheStatItemDTO item) {
        CacheStatEntity entity = new CacheStatEntity();
        entity.setAppName(dto.getAppName());
        entity.setInstanceId(dto.getInstanceId());
        entity.setTenantId(dto.getTenantId());
        entity.setGroupName(item.getGroup());
        entity.setCacheName(item.getCacheName());
        entity.setStatStart(toLocalDateTime(dto.getStatStartTime()));
        entity.setStatEnd(toLocalDateTime(dto.getStatEndTime()));
        entity.setGetHit(item.getGetHitCount());
        entity.setGetMiss(item.getGetMissCount());
        entity.setGetExpire(item.getGetExpireCount());
        entity.setGetFail(item.getGetFailCount());
        entity.setPutSuccess(item.getPutSuccessCount());
        entity.setPutFail(item.getPutFailCount());
        entity.setRemoveSuccess(item.getRemoveSuccessCount());
        entity.setRemoveFail(item.getRemoveFailCount());
        entity.setLoadSuccess(item.getLoadSuccessCount());
        entity.setLoadFail(item.getLoadFailCount());
        entity.setAvgGetTime(item.getAvgGetTime());
        entity.setAvgPutTime(item.getAvgPutTime());
        entity.setHitRate(item.getHitRate());
        entity.setQps(item.getQps());
        entity.setPutTps(item.getPutTps());
        return entity;
    }

    private LocalDateTime toLocalDateTime(Long epochMillis) {
        if (epochMillis == null || epochMillis <= 0) {
            return LocalDateTime.now();
        }
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), ZoneId.systemDefault());
    }
}
