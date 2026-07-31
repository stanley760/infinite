package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.framework.web.domain.aggregate.AggregateRoot;
import io.adana.infinite.system.domain.model.valueobject.OperateLogId;
import lombok.Getter;
import lombok.Setter;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-07-30 9:50
 */
@Getter
@Setter
public class OperateLog extends AggregateRoot {

    private OperateLogId logId;

    private String traceId;

    private Long userId;

    private Integer userType;

    private String type;

    private String subType;

    private Long bizId;

    private String action;

    private String extra;

    private String requestMethod;

    private String requestUrl;

    private String userIp;

    private String userAgent;

    private OperateLog(
            String traceId,
            Long userId,
            Integer userType,
            String type,
            String subType,
            Long bizId,
            String action,
            String extra,
            String requestMethod,
            String requestUrl,
            String userIp,
            String userAgent) {
        this.traceId = traceId;
        this.userId = userId;
        this.userType = userType;
        this.type = type;
        this.subType = subType;
        this.bizId = bizId;
        this.action = action;
        this.extra = extra;
        this.requestMethod = requestMethod;
        this.requestUrl = requestUrl;
        this.userIp = userIp;
        this.userAgent = userAgent;
    }

    public static OperateLog create(
            String traceId,
            Long userId,
            Integer userType,
            String type,
            String subType,
            Long bizId,
            String action,
            String extra,
            String requestMethod,
            String requestUrl,
            String userIp,
            String userAgent) {
        OperateLog log =
                new OperateLog(
                        traceId,
                        userId,
                        userType,
                        type,
                        subType,
                        bizId,
                        action,
                        extra,
                        requestMethod,
                        requestUrl,
                        userIp,
                        userAgent);
        return log;
    }

    public void assignId(OperateLogId logId) {
        if (this.logId != null) {
            throw new IllegalStateException("PostId already assigned");
        }
        this.logId = logId;
    }
}
