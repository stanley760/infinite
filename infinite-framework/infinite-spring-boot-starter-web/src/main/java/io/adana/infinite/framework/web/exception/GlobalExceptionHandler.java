package io.adana.infinite.framework.web.exception;


import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.yaml.snakeyaml.constructor.DuplicateKeyException;


/**
 * @author sakura
 * @date 2020/7/22 16:33
 * @description the function of intercepted Exception within the back-end
 */
// todo 
@RestControllerAdvice(basePackages = "io.adana.infinite")
public class GlobalExceptionHandler {
    private final Logger log = LoggerFactory.getLogger(this.getClass());

    @PostConstruct
    private void init() {
        log.info("Global Exception handler started.");
    }

    /**
     * the function which display in back-end.
     *
     * @param ex {@link ServerException}
     * @return {@link BaseResponse}
     */
    @ExceptionHandler(ServerException.class)
    public BaseResponse<Void> handlePreException(ServerException ex) {
        BaseResponse<Void> resp = new BaseResponse<>();
        resp.setCode(ex.getCode());
        resp.setMsg(ex.getMsg());
        log.error(ex.getMessage(), ex);
        return resp;
    }

    /**
     * deal the situation which is not found.
     *
     * @param e exception
     * @return {@link BaseResponse}
     */
    @ExceptionHandler(NoHandlerFoundException.class)
    public BaseResponse<String> handlerNoFoundException(Exception e) {
        log.error(e.getMessage(), e);
        return BaseResponse.error(ResultCodeEnum.RESULT_NOT_FOUND, "路径不存在，请检查路径是否正确");
    }

    /**
     * deal the situation which exist same records.
     *
     * @param e exception
     * @return {@link BaseResponse}
     */
    @ExceptionHandler(DuplicateKeyException.class)
    public BaseResponse<String> handleDuplicateKeyException(DuplicateKeyException e) {
        log.error(e.getMessage(), e);
        return BaseResponse.error(ResultCodeEnum.RESULT_EXIST, "数据库中已存在该记录");
    }

    /**
     * deal the situation which display the message of thread exception.
     *
     * @param e exception
     * @return {@link BaseResponse}
     */
    @ExceptionHandler(Exception.class)
    public BaseResponse<Throwable> handleException(Exception e) {
        log.error(e.getMessage(), e);
        return BaseResponse.error(ResultCodeEnum.RESULT_ERROR, e.getCause());
    }

}
