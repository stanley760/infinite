package io.adana.infinite.framework.web.exception;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.google.common.util.concurrent.UncheckedExecutionException;
import io.adana.infinite.framework.common.biz.logger.ApiErrorLogCommonApi;
import io.adana.infinite.framework.common.biz.logger.dto.ApiErrorLogCreateReqDTO;
import io.adana.infinite.framework.common.domain.consts.CommonBizConstant;
import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.utils.ServletUtil;
import io.adana.infinite.framework.common.utils.TraceUtils;
import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import io.adana.infinite.framework.web.utils.WebFrameworkUtil;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ValidationException;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.SetUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.util.Assert;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * @author sakura
 * @date 2020/7/22 16:33
 * @description the function of intercepted Exception within the back-end
 */
@RestControllerAdvice
public class GlobalExceptionHandler {
    public static final Set<String> IGNORE_ERROR_MESSAGES = SetUtils.hashSet("无效的刷新令牌");
    private final Logger log = LoggerFactory.getLogger(this.getClass());
    private final String applicationName;

    private final ApiErrorLogCommonApi apiErrorLogApi;

    public GlobalExceptionHandler(String applicationName, ApiErrorLogCommonApi apiErrorLogApi) {
        this.applicationName = applicationName;
        this.apiErrorLogApi = apiErrorLogApi;
    }

    /**
     * 处理所有异常，主要是提供给 Filter 使用 因为 Filter 不走 SpringMVC 的流程，但是我们又需要兜底处理异常，所以这里提供一个全量的异常处理过程，保持逻辑统一。
     *
     * @param request 请求
     * @param ex      异常
     * @return 通用返回
     */
    public BaseResponse<?> allExceptionHandler(HttpServletRequest request, Throwable ex) {
        if (ex instanceof MissingServletRequestParameterException) {
            return missingServletRequestParameterExceptionHandler(
                    (MissingServletRequestParameterException) ex);
        }
        if (ex instanceof MethodArgumentTypeMismatchException) {
            return methodArgumentTypeMismatchExceptionHandler(
                    (MethodArgumentTypeMismatchException) ex);
        }
        if (ex instanceof MethodArgumentNotValidException) {
            return methodArgumentNotValidExceptionExceptionHandler(
                    (MethodArgumentNotValidException) ex);
        }
        if (ex instanceof BindException) {
            return bindExceptionHandler((BindException) ex);
        }
        if (ex instanceof ConstraintViolationException) {
            return constraintViolationExceptionHandler((ConstraintViolationException) ex);
        }
        if (ex instanceof ValidationException) {
            return validationException((ValidationException) ex);
        }
        if (ex instanceof MaxUploadSizeExceededException) {
            return maxUploadSizeExceededExceptionHandler((MaxUploadSizeExceededException) ex);
        }
        if (ex instanceof NoHandlerFoundException) {
            return noHandlerFoundExceptionHandler((NoHandlerFoundException) ex);
        }
        if (ex instanceof NoResourceFoundException) {
            return noResourceFoundExceptionHandler(request, (NoResourceFoundException) ex);
        }
        if (ex instanceof HttpRequestMethodNotSupportedException) {
            return httpRequestMethodNotSupportedExceptionHandler(
                    (HttpRequestMethodNotSupportedException) ex);
        }
        if (ex instanceof HttpMediaTypeNotSupportedException) {
            return httpMediaTypeNotSupportedExceptionHandler(
                    (HttpMediaTypeNotSupportedException) ex);
        }
        if (ex instanceof ServerException) {
            return serverExceptionHandler((ServerException) ex);
        }
        if (ex instanceof AccessDeniedException) {
            return accessDeniedExceptionHandler(request, (AccessDeniedException) ex);
        }
        return defaultExceptionHandler(request, ex);
    }

    @PostConstruct
    private void init() {
        log.info("Global Exception handler started.");
    }

    @ExceptionHandler(value = MissingServletRequestParameterException.class)
    public BaseResponse<?> missingServletRequestParameterExceptionHandler(
            MissingServletRequestParameterException ex) {
        log.warn("[missingServletRequestParameterExceptionHandler]", ex);
        return BaseResponse.error(
                CommonBizConstant.PARAM_INVALID_CODE,
                String.format("请求参数缺失:%s", ex.getParameterName()));
    }

    /**
     * 处理 SpringMVC 请求参数类型错误
     *
     * <p>例如说，接口上设置了 @RequestParam("xx") 参数为 Integer，结果传递 xx 参数类型为 String
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public BaseResponse<?> methodArgumentTypeMismatchExceptionHandler(
            MethodArgumentTypeMismatchException ex) {
        log.warn("[methodArgumentTypeMismatchExceptionHandler]", ex);
        return BaseResponse.error(
                CommonBizConstant.PARAM_INVALID_CODE,
                String.format("请求参数类型错误:%s", ex.getMessage()));
    }

    /**
     * 处理 SpringMVC 参数校验不正确
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public BaseResponse<?> methodArgumentNotValidExceptionExceptionHandler(
            MethodArgumentNotValidException ex) {
        log.warn("[methodArgumentNotValidExceptionExceptionHandler]", ex);
        // 获取 errorMessage
        String errorMessage = null;
        FieldError fieldError = ex.getBindingResult().getFieldError();
        if (fieldError == null) {
            // 组合校验，参考自 https://t.zsxq.com/3HVTx
            List<ObjectError> allErrors = ex.getBindingResult().getAllErrors();
            if (CollectionUtils.isNotEmpty(allErrors)) {
                errorMessage = allErrors.get(0).getDefaultMessage();
            }
        } else {
            errorMessage = fieldError.getDefaultMessage();
        }
        // 转换 BaseResponse
        if (StringUtils.isEmpty(errorMessage)) {
            return BaseResponse.error(CommonBizConstant.PARAM_INVALID_CODE);
        }
        return BaseResponse.error(
                CommonBizConstant.PARAM_INVALID_CODE, String.format("请求参数不正确:%s", errorMessage));
    }

    /**
     * 处理 SpringMVC 参数绑定不正确，本质上也是通过 Validator 校验
     */
    @ExceptionHandler(BindException.class)
    public BaseResponse<?> bindExceptionHandler(BindException ex) {
        log.warn("[handleBindException]", ex);
        FieldError fieldError = ex.getFieldError();
        assert fieldError != null;
        return BaseResponse.error(
                CommonBizConstant.PARAM_INVALID_CODE,
                String.format("请求参数不正确:%s", fieldError.getDefaultMessage()));
    }

    /**
     * 处理 SpringMVC 请求参数类型错误
     *
     * <p>例如说，接口上设置了 @RequestBody 实体中 xx 属性类型为 Integer，结果传递 xx 参数类型为 String
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @SuppressWarnings("PatternVariableCanBeUsed")
    public BaseResponse<?> methodArgumentTypeInvalidFormatExceptionHandler(
            HttpMessageNotReadableException ex) {
        log.warn("[methodArgumentTypeInvalidFormatExceptionHandler]", ex);
        if (ex.getCause() instanceof InvalidFormatException) {
            InvalidFormatException invalidFormatException = (InvalidFormatException) ex.getCause();
            return BaseResponse.error(
                    CommonBizConstant.PARAM_INVALID_CODE,
                    String.format("请求参数类型错误:%s", invalidFormatException.getValue()));
        }
        if (Strings.CI.startsWith(ex.getMessage(), "Required request body is missing")) {
            return BaseResponse.error(
                    CommonBizConstant.PARAM_INVALID_CODE, "请求参数类型错误: request body 缺失");
        }
        return defaultExceptionHandler(ServletUtil.getRequest(), ex);
    }

    /**
     * 处理 Validator 校验不通过产生的异常
     */
    @ExceptionHandler(value = ConstraintViolationException.class)
    public BaseResponse<?> constraintViolationExceptionHandler(ConstraintViolationException ex) {
        log.warn("[constraintViolationExceptionHandler]", ex);
        ConstraintViolation<?> constraintViolation = ex.getConstraintViolations().iterator().next();
        return BaseResponse.error(
                CommonBizConstant.PARAM_INVALID_CODE,
                String.format("请求参数不正确:%s", constraintViolation.getMessage()));
    }

    /**
     * 处理 Dubbo Consumer 本地参数校验时，抛出的 ValidationException 异常
     */
    @ExceptionHandler(value = ValidationException.class)
    public BaseResponse<?> validationException(ValidationException ex) {
        log.warn("[constraintViolationExceptionHandler]", ex);
        // 无法拼接明细的错误信息，因为 Dubbo Consumer 抛出 ValidationException 异常时，是直接的字符串信息，且人类不可读
        return BaseResponse.error(CommonBizConstant.PARAM_INVALID_CODE);
    }

    /**
     * 处理上传文件过大异常
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public BaseResponse<?> maxUploadSizeExceededExceptionHandler(
            MaxUploadSizeExceededException ex) {
        log.error("[maxUploadSizeExceededExceptionHandler]", ex);
        return BaseResponse.error(CommonBizConstant.PARAM_INVALID_CODE, "上传文件过大，请调整后重试");
    }

    /**
     * 处理 SpringMVC 请求地址不存在
     *
     * <p>注意，它需要设置如下两个配置项： 1. spring.mvc.throw-exception-if-no-handler-found 为 true 2.
     * spring.mvc.static-path-pattern 为 /statics/**
     */
    @ExceptionHandler(NoHandlerFoundException.class)
    public BaseResponse<?> noHandlerFoundExceptionHandler(NoHandlerFoundException ex) {
        log.warn("[noHandlerFoundExceptionHandler]", ex);
        return BaseResponse.error(
                CommonBizConstant.NOT_FOUND_CODE, String.format("请求地址不存在:%s", ex.getRequestURL()));
    }

    /**
     * 处理 SpringMVC 请求地址不存在
     */
    @ExceptionHandler(NoResourceFoundException.class)
    private BaseResponse<?> noResourceFoundExceptionHandler(
            HttpServletRequest req, NoResourceFoundException ex) {
        log.warn("[noResourceFoundExceptionHandler, request:{}, error:]", req, ex);
        return BaseResponse.error(
                CommonBizConstant.NOT_FOUND_CODE,
                String.format("请求地址不存在:%s", ex.getResourcePath()));
    }

    /**
     * 处理 SpringMVC 请求方法不正确
     *
     * <p>例如说，A 接口的方法为 GET 方式，结果请求方法为 POST 方式，导致不匹配
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public BaseResponse<?> httpRequestMethodNotSupportedExceptionHandler(
            HttpRequestMethodNotSupportedException ex) {
        log.warn("[httpRequestMethodNotSupportedExceptionHandler]", ex);
        return BaseResponse.error(
                CommonBizConstant.REQUEST_METHOD_NOT_ALLOWED_CODE,
                String.format("请求方法不正确:%s", ex.getMessage()));
    }

    /**
     * 处理 SpringMVC 请求的 Content-Type 不正确
     *
     * <p>例如说，A 接口的 Content-Type 为 application/json，结果请求的 Content-Type 为
     * application/octet-stream，导致不匹配
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public BaseResponse<?> httpMediaTypeNotSupportedExceptionHandler(
            HttpMediaTypeNotSupportedException ex) {
        log.warn("[httpMediaTypeNotSupportedExceptionHandler]", ex);
        return BaseResponse.error(
                CommonBizConstant.PARAM_INVALID_CODE, String.format("请求类型不正确:%s", ex.getMessage()));
    }

    /**
     * 处理 Spring Security 权限不足的异常 来源是，使用 @PreAuthorize 注解，AOP 进行权限拦截
     */
    @ExceptionHandler(value = AccessDeniedException.class)
    public BaseResponse<?> accessDeniedExceptionHandler(
            HttpServletRequest req, AccessDeniedException ex) {
        log.warn(
                "[accessDeniedExceptionHandler][userId({}) 无法访问 url({})]",
                WebFrameworkUtil.getLoginUserId(req),
                req.getRequestURL(),
                ex);
        return BaseResponse.error(CommonBizConstant.RESOURCE_FORBIDDEN_CODE);
    }

    /**
     * 处理 Guava UncheckedExecutionException
     *
     * <p>例如说，缓存加载报错，可见 <a href="https://t.zsxq.com/UszdH">https://t.zsxq.com/UszdH</a>
     */
    @ExceptionHandler(value = UncheckedExecutionException.class)
    public BaseResponse<?> uncheckedExecutionExceptionHandler(
            HttpServletRequest req, UncheckedExecutionException ex) {
        return allExceptionHandler(req, ex.getCause());
    }

    /**
     * the function which display in back-end.
     *
     * @param ex {@link ServerException}
     * @return {@link BaseResponse}
     */
    @ExceptionHandler(ServerException.class)
    public BaseResponse<Void> serverExceptionHandler(ServerException ex) {
        if (!IGNORE_ERROR_MESSAGES.contains(ex.getMessage())) {
            // 即使打印，也只打印第一层 StackTraceElement，并且使用 warn 在控制台输出，更容易看到
            try {
                StackTraceElement[] stackTraces = ex.getStackTrace();
                for (StackTraceElement stackTrace : stackTraces) {
                    if (ObjectUtils.notEqual(
                            stackTrace.getClassName(), ServerException.class.getName())) {
                        log.warn("[serverExceptionHandler]\n\t{}", stackTrace);
                        break;
                    }
                }
            } catch (Exception ignored) {
                // 忽略日志，避免影响主流程
            }
        }
        return BaseResponse.error(ex.getCode(), ex.getMessage());
    }

    /**
     * deal the situation which is not found.
     *
     * @param e exception
     * @return {@link BaseResponse}
     */
    @ExceptionHandler(NoHandlerFoundException.class)
    public BaseResponse<String> noHandlerFoundExceptionHandler(Exception e) {
        log.error(e.getMessage(), e);
        return BaseResponse.error(ResultCodeEnum.RESULT_NOT_FOUND, "路径不存在，请检查路径是否正确");
    }

    /**
     * 处理系统异常，兜底处理所有的一切
     */
    @ExceptionHandler(value = Exception.class)
    public BaseResponse<?> defaultExceptionHandler(HttpServletRequest req, Throwable ex) {
        if (ex.getCause() != null && ex.getCause() instanceof ServerException) {
            return serverExceptionHandler((ServerException) ex.getCause());
        }

        // 情况二：处理异常
        log.error("[defaultExceptionHandler]", ex);
        // 插入异常日志
        createExceptionLog(req, ex);
        // 返回 ERROR CommonResult
        return BaseResponse.error(ResultCodeEnum.SYSTEM_ERROR);
    }

    private void createExceptionLog(HttpServletRequest req, Throwable e) {
        // 插入错误日志
        ApiErrorLogCreateReqDTO errorLog = new ApiErrorLogCreateReqDTO();
        try {
            // 初始化 errorLog
            buildExceptionLog(errorLog, req, e);
            // 执行插入 errorLog
            apiErrorLogApi.createApiErrorLogAsync(errorLog);
        } catch (Throwable th) {
            log.error(
                    "[createExceptionLog][url({}) log({}) 发生异常]",
                    req.getRequestURI(),
                    JacksonUtil.toJsonString(errorLog),
                    th);
        }
    }

    private void buildExceptionLog(
            ApiErrorLogCreateReqDTO errorLog, HttpServletRequest request, Throwable e) {
        // 处理用户信息
        errorLog.setUserId(WebFrameworkUtil.getLoginUserId(request));
        errorLog.setUserType(WebFrameworkUtil.getLoginUserType(request));
        // 设置异常字段
        errorLog.setExceptionName(e.getClass().getName());
        errorLog.setExceptionMessage(ExceptionUtils.getMessage(e));
        errorLog.setExceptionRootCauseMessage(ExceptionUtils.getRootCauseMessage(e));
        errorLog.setExceptionStackTrace(Arrays.toString(ExceptionUtils.getRootCauseStackTrace(e)));
        StackTraceElement[] stackTraceElements = e.getStackTrace();
        Assert.notEmpty(stackTraceElements, "异常 stackTraceElements 不能为空");
        StackTraceElement stackTraceElement = stackTraceElements[0];
        errorLog.setExceptionClassName(stackTraceElement.getClassName());
        errorLog.setExceptionFileName(stackTraceElement.getFileName());
        errorLog.setExceptionMethodName(stackTraceElement.getMethodName());
        errorLog.setExceptionLineNumber(stackTraceElement.getLineNumber());
        // 设置其它字段
        errorLog.setTraceId(TraceUtils.getTraceId());
        errorLog.setApplicationName(applicationName);
        errorLog.setRequestUrl(request.getRequestURI());
        Map<String, Object> requestParams =
                Map.of(
                        "query",
                        ServletUtil.getParamMap(request),
                        "body",
                        StringUtils.defaultString(ServletUtil.getBody(request)));
        errorLog.setRequestParams(JacksonUtil.toJsonString(requestParams));
        errorLog.setRequestMethod(request.getMethod());
        errorLog.setUserAgent(ServletUtil.getUserAgent(request));
        errorLog.setUserIp(ServletUtil.getClientIP(request));
        errorLog.setExceptionTime(LocalDateTime.now());
    }
}
