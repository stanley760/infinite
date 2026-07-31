package io.adana.infinite.infrabase.biz.domain.model.aggregate;

import io.adana.infinite.framework.web.domain.aggregate.AggregateRoot;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.AccessLogId;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-07-31 23:00
 */
@Getter
public class ApiAccessLog extends AggregateRoot {

    /**
     * {@link #requestParams} 的最大长度
     */
    public static final Integer REQUEST_PARAMS_MAX_LENGTH = 8000;

    /**
     * {@link #resultMsg} 的最大长度
     */
    public static final Integer RESULT_MSG_MAX_LENGTH = 512;

    private AccessLogId logId;

    private String traceId;

    private Long userId;

    private Integer userType;

    private String applicationName;

    private String requestMethod;

    private String requestUrl;

    private String requestParams;

    private String responseBody;

    private String userIp;

    private String userAgent;

    private String operateModule;

    private String operateName;

    private Integer operateType;

    private LocalDateTime beginTime;

    private LocalDateTime endTime;

    private Integer duration;

    private Integer resultCode;

    private String resultMsg;

    public ApiAccessLog(String traceId, Long userId,
                        Integer userType, String applicationName,
                        String requestMethod, String requestUrl,
                        String requestParams, String responseBody,
                        String userIp, String userAgent,
                        String operateModule, String operateName,
                        Integer operateType, LocalDateTime beginTime,
                        LocalDateTime endTime, Integer duration,
                        Integer resultCode, String resultMsg) {
        super();
        this.traceId = traceId;
        this.userId = userId;
        this.userType = userType;
        this.applicationName = applicationName;
        this.requestMethod = requestMethod;
        this.requestUrl = requestUrl;
        this.requestParams = requestParams;
        this.responseBody = responseBody;
        this.userIp = userIp;
        this.userAgent = userAgent;
        this.operateModule = operateModule;
        this.operateName = operateName;
        this.operateType = operateType;
        this.beginTime = beginTime;
        this.endTime = endTime;
        this.duration = duration;
        this.resultCode = resultCode;
        this.resultMsg = resultMsg;
    }

    public static ApiAccessLog create(String traceId, Long userId,
                                      Integer userType, String applicationName,
                                      String requestMethod, String requestUrl,
                                      String requestParams, String responseBody,
                                      String userIp, String userAgent,
                                      String operateModule, String operateName,
                                      Integer operateType, LocalDateTime beginTime,
                                      LocalDateTime endTime, Integer duration,
                                      Integer resultCode, String resultMsg) {
        return new ApiAccessLog(traceId, userId, userType, applicationName, requestMethod, requestUrl,
                requestParams, responseBody, userIp, userAgent, operateModule, operateName, operateType,
                beginTime, endTime, duration, resultCode, resultMsg);
    }

    public void assignId(AccessLogId logId) {
        if (this.logId != null) {
            throw new IllegalStateException("DeptId already assigned");
        }
        this.logId = logId;
    }
}
