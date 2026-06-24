package io.adana.infinite.framework.web.filters;

import static io.adana.infinite.framework.web.interceptor.ApiAccessLogInterceptor.ATTRIBUTE_HANDLER_METHOD;

import io.adana.infinite.framework.common.biz.logger.ApiAccessLogCommonApi;
import io.adana.infinite.framework.common.biz.logger.dto.ApiAccessLogCreateReqDTO;
import io.adana.infinite.framework.common.domain.consts.CommonBizConstant;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.utils.ServletUtil;
import io.adana.infinite.framework.common.utils.TraceUtils;
import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import io.adana.infinite.framework.web.annotation.ApiAccessLog;
import io.adana.infinite.framework.web.config.WebProperties;
import io.adana.infinite.framework.web.domain.enums.OperateTypeEnum;
import io.adana.infinite.framework.web.utils.WebFrameworkUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;
import tools.jackson.databind.JsonNode;

/**
 * API 访问日志 Filter 目的：记录 API 访问日志到数据库中
 *
 * @author ss
 */
@Slf4j
public class ApiAccessLogFilter extends ApiRequestFilter {

    private static final String[] SANITIZE_KEYS =
            new String[] {"password", "token", "accessToken", "refreshToken"};

    private final String applicationName;

    private final ApiAccessLogCommonApi apiAccessLogApi;

    public ApiAccessLogFilter(
            WebProperties webProperties,
            String applicationName,
            ApiAccessLogCommonApi apiAccessLogApi) {
        super(webProperties);
        this.applicationName = applicationName;
        this.apiAccessLogApi = apiAccessLogApi;
    }

    @Override
    @SuppressWarnings("NullableProblems")
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        // 获得开始时间
        LocalDateTime beginTime = LocalDateTime.now();
        // 提前获得参数，避免 XssFilter 过滤处理
        Map<String, String> queryString = ServletUtil.getParamMap(request);
        String requestBody =
                ServletUtil.isJsonRequest(request) ? ServletUtil.getBody(request) : null;

        try {
            // 继续过滤器
            filterChain.doFilter(request, response);
            // 正常执行，记录日志
            createApiAccessLog(request, beginTime, queryString, requestBody, null);
        } catch (Exception ex) {
            // 异常执行，记录日志
            createApiAccessLog(request, beginTime, queryString, requestBody, ex);
            throw ex;
        }
    }

    private void createApiAccessLog(
            HttpServletRequest request,
            LocalDateTime beginTime,
            Map<String, String> queryString,
            String requestBody,
            Exception ex) {
        ApiAccessLogCreateReqDTO accessLog = new ApiAccessLogCreateReqDTO();
        try {
            boolean enable =
                    buildApiAccessLog(accessLog, request, beginTime, queryString, requestBody, ex);
            if (!enable) {
                return;
            }
            apiAccessLogApi.createApiAccessLogAsync(accessLog);
        } catch (Throwable th) {
            log.error(
                    "[createApiAccessLog][url({}) log({}) 发生异常]",
                    request.getRequestURI(),
                    JacksonUtil.toJsonString(accessLog),
                    th);
        }
    }

    private boolean buildApiAccessLog(
            ApiAccessLogCreateReqDTO accessLog,
            HttpServletRequest request,
            LocalDateTime beginTime,
            Map<String, String> queryString,
            String requestBody,
            Exception ex) {
        // 判断：是否要记录操作日志
        HandlerMethod handlerMethod =
                (HandlerMethod) request.getAttribute(ATTRIBUTE_HANDLER_METHOD);
        ApiAccessLog accessLogAnnotation = null;
        if (handlerMethod != null) {
            accessLogAnnotation = handlerMethod.getMethodAnnotation(ApiAccessLog.class);
            if (accessLogAnnotation != null && BooleanUtils.isFalse(accessLogAnnotation.enable())) {
                return false;
            }
        }

        // 处理用户信息
        accessLog
                .setUserId(WebFrameworkUtil.getLoginUserId(request))
                .setUserType(WebFrameworkUtil.getLoginUserType(request));
        // 设置访问结果
        BaseResponse<?> result = WebFrameworkUtil.getBaseResponse(request);
        if (result != null) {
            accessLog.setResultCode(result.getCode()).setResultMsg(result.getMsg());
        } else if (ex != null) {
            accessLog
                    .setResultCode(CommonBizConstant.SERVER_ERROR_CODE)
                    .setResultMsg(ExceptionUtils.getRootCauseMessage(ex));
        } else {
            accessLog.setResultCode(CommonBizConstant.SERVER_SUCCESS_CODE).setResultMsg("");
        }
        // 设置请求字段
        accessLog
                .setTraceId(TraceUtils.getTraceId())
                .setApplicationName(applicationName)
                .setRequestUrl(request.getRequestURI())
                .setRequestMethod(request.getMethod())
                .setUserAgent(ServletUtil.getUserAgent(request))
                .setUserIp(ServletUtil.getClientIP(request));
        String[] sanitizeKeys =
                accessLogAnnotation != null ? accessLogAnnotation.sanitizeKeys() : null;
        Boolean requestEnable =
                accessLogAnnotation != null ? accessLogAnnotation.requestEnable() : Boolean.TRUE;
        // 默认记录，所以判断 !false
        if (!BooleanUtils.isFalse(requestEnable)) {
            String query = sanitizeMap(queryString, sanitizeKeys);
            String reqBody = sanitizeJson(requestBody, sanitizeKeys);

            Map<String, Object> requestParams =
                    Map.of(
                            "query",
                            StringUtils.defaultString(query),
                            "body",
                            StringUtils.defaultString(reqBody));
            accessLog.setRequestParams(JacksonUtil.toJsonString(requestParams));
        }
        Boolean responseEnable =
                accessLogAnnotation != null ? accessLogAnnotation.responseEnable() : Boolean.FALSE;
        // 默认不记录，默认强制要求 true
        if (BooleanUtils.isTrue(responseEnable)) {
            accessLog.setResponseBody(sanitizeJson(result, sanitizeKeys));
        }
        // 持续时间
        int duration =
                (int) ChronoUnit.MILLIS.between(accessLog.getBeginTime(), accessLog.getEndTime());
        accessLog.setBeginTime(beginTime).setEndTime(LocalDateTime.now()).setDuration(duration);

        // 操作模块
        if (handlerMethod != null) {
            Tag tagAnnotation = handlerMethod.getBeanType().getAnnotation(Tag.class);
            Operation operationAnnotation = handlerMethod.getMethodAnnotation(Operation.class);
            String operateModule =
                    accessLogAnnotation != null
                                    && StringUtils.isNotBlank(accessLogAnnotation.operateModule())
                            ? accessLogAnnotation.operateModule()
                            : tagAnnotation != null
                                    ? Objects.requireNonNullElse(
                                            tagAnnotation.name(), tagAnnotation.description())
                                    : null;
            String operateName =
                    accessLogAnnotation != null
                                    && StringUtils.isNotBlank(accessLogAnnotation.operateName())
                            ? accessLogAnnotation.operateName()
                            : operationAnnotation != null ? operationAnnotation.summary() : null;
            OperateTypeEnum operateType =
                    accessLogAnnotation != null && accessLogAnnotation.operateType().length > 0
                            ? accessLogAnnotation.operateType()[0]
                            : parseOperateLogType(request);
            accessLog
                    .setOperateModule(operateModule)
                    .setOperateName(operateName)
                    .setOperateType(operateType.getType());
        }
        return true;
    }

    // ========== 解析 @ApiAccessLog、@Swagger 注解  ==========

    private static OperateTypeEnum parseOperateLogType(HttpServletRequest request) {
        RequestMethod requestMethod = RequestMethod.resolve(request.getMethod());
        if (requestMethod == null) {
            return OperateTypeEnum.OTHER;
        }
        return switch (requestMethod) {
            case GET -> OperateTypeEnum.GET;
            case POST -> OperateTypeEnum.CREATE;
            case PUT -> OperateTypeEnum.UPDATE;
            case DELETE -> OperateTypeEnum.DELETE;
            default -> OperateTypeEnum.OTHER;
        };
    }

    // ========== 请求和响应的脱敏逻辑，移除类似 password、token 等敏感字段 ==========

    private static String sanitizeMap(Map<String, ?> map, String[] sanitizeKeys) {
        if (CollectionUtils.isEmpty(map)) {
            return null;
        }
        if (sanitizeKeys != null) {
            Arrays.stream(sanitizeKeys).forEach(map::remove);
        }

        Arrays.stream(SANITIZE_KEYS).forEach(map::remove);
        return JacksonUtil.toJsonString(map);
    }

    private static String sanitizeJson(String jsonString, String[] sanitizeKeys) {
        if (StringUtils.isEmpty(jsonString)) {
            return null;
        }
        try {
            JsonNode rootNode = JacksonUtil.parseTree(jsonString);
            sanitizeJson(rootNode, sanitizeKeys);
            return JacksonUtil.toJsonString(rootNode);
        } catch (Exception e) {
            // 脱敏失败的情况下，直接忽略异常，避免影响用户请求
            log.error("[sanitizeJson][脱敏({}) 发生异常]", jsonString, e);
            return jsonString;
        }
    }

    private static String sanitizeJson(BaseResponse<?> commonResult, String[] sanitizeKeys) {
        if (commonResult == null) {
            return null;
        }
        String jsonString = JacksonUtil.toJsonString(commonResult);
        try {
            JsonNode rootNode = JacksonUtil.parseTree(jsonString);
            sanitizeJson(rootNode.get("data"), sanitizeKeys);
            return JacksonUtil.toJsonString(rootNode);
        } catch (Exception e) {
            // 脱敏失败的情况下，直接忽略异常，避免影响用户请求
            log.error("[sanitizeJson][脱敏({}) 发生异常]", jsonString, e);
            return jsonString;
        }
    }

    private static void sanitizeJson(JsonNode node, String[] sanitizeKeys) {
        // 情况一：数组，遍历处理
        if (node.isArray()) {
            for (JsonNode childNode : node) {
                sanitizeJson(childNode, sanitizeKeys);
            }
            return;
        }
        // 情况二：非 Object，只是某个值，直接返回
        if (!node.isObject()) {
            return;
        }
        //  情况三：Object，遍历处理
        Iterator<Map.Entry<String, JsonNode>> iterator = node.properties().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, JsonNode> entry = iterator.next();
            if (ArrayUtils.contains(sanitizeKeys, entry.getKey())
                    || ArrayUtils.contains(SANITIZE_KEYS, entry.getKey())) {
                iterator.remove();
                continue;
            }
            sanitizeJson(entry.getValue(), sanitizeKeys);
        }
    }
}
