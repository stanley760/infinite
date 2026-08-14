package io.adana.infinite.infrabase.biz.domain.model.valueobject;

import java.time.LocalDateTime;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-08-11 9:23
 */
public record ProcessInfo(
        // 处理状态 枚举 {@link io.adana.infinite.infrabase.api.domain.enums.ApiErrorLogProcessStatusEnum}
        Integer processStatus,
        // 处理时间
        LocalDateTime processTime,
        // 处理用户编号 关联 userId
        Long processUserId) {}
