package io.adana.infinite.infrabase.biz.domain.repository;

import io.adana.infinite.infrabase.biz.domain.model.aggregate.ApiErrorLog;

import java.util.Optional;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-08-10 17:30
 */
public interface ApiErrorLogRepository {

    Long save(ApiErrorLog apiErrorLog);

    /**
     * 获得 API 错误日志
     *
     * @param id 编号
     * @return API 错误日志
     */
    Optional<ApiErrorLog> getApiErrorLog(Long id);


    /**
     * 更新 API 错误日志已处理
     *
     * @param id            API 日志编号
     * @param processStatus 处理结果
     * @param processUserId 处理人
     */
    void updateApiErrorLogProcess(Long id, Integer processStatus, Long processUserId);

    /**
     * 清理 exceedDay 天前的错误日志
     *
     * @param exceedDay   超过多少天就进行清理
     * @param deleteLimit 清理的间隔条数
     */
    Integer deleteErrorLog(Integer exceedDay, Integer deleteLimit);
}
