package io.adana.infinite.infrabase.biz.domain.model.valueobject;

import java.time.LocalDateTime;

/**
 * 时间画像值对象
 *
 * <p>封装请求执行的时间维度：开始时间、结束时间、持续时长。 三者具有强一致性约束——duration 应等于 endTime - beginTime， 收敛为值对象后可在构造时统一校验。
 *
 * @author stanley
 */
public record TimeProfile(
        /** 开始请求时间 */
        LocalDateTime beginTime,
        /** 结束请求时间 */
        LocalDateTime endTime,
        /** 执行时长，单位：毫秒 */
        Integer duration) {

    public TimeProfile {
        if (beginTime == null) {
            throw new IllegalArgumentException("开始请求时间不能为空");
        }
        if (endTime == null) {
            throw new IllegalArgumentException("结束请求时间不能为空");
        }
        if (duration == null) {
            throw new IllegalArgumentException("执行时长不能为空");
        }
        if (endTime.isBefore(beginTime)) {
            throw new IllegalArgumentException("结束时间不能早于开始时间");
        }
    }
}
