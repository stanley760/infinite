package io.adana.infinite.dependencies.exception;


import io.adana.infinite.dependencies.domain.enums.ResultCodeEnum;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.yaml.snakeyaml.constructor.DuplicateKeyException;

import javax.annotation.PostConstruct;

/**
 * @author sakura
 * @date 2020/7/22 16:33
 * @description the function of intercepted Exception within the back-end
 */
@RestControllerAdvice(basePackages="io.adana.infinite.**")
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
     * @return {@link io.adana.infinite.dependencies.exception.BaseResponse}
     */
    @ExceptionHandler(ServerException.class)
    public io.adana.infinite.dependencies.exception.BaseResponse<Void> handlePreException(ServerException ex) {
        io.adana.infinite.dependencies.exception.BaseResponse<Void> resp = new io.adana.infinite.dependencies.exception.BaseResponse<>();
        resp.setCode(ex.getCode());
        resp.setMsg(ex.getMsg());
        log.error(ex.getMessage(), ex);
        return resp;
    }

    /**
     * deal the situation which is not found.
     *
     * @param e exception
     * @return {@link io.adana.infinite.dependencies.exception.BaseResponse}
     */
    @ExceptionHandler(NoHandlerFoundException.class)
    public io.adana.infinite.dependencies.exception.BaseResponse<String> handlerNoFoundException(Exception e) {
        log.error(e.getMessage(), e);
        return io.adana.infinite.dependencies.exception.BaseResponse.error(ResultCodeEnum.RESULT_NOT_FOUND, "路径不存在，请检查路径是否正确");
    }

    /**
     * deal the situation which exist same records.
     *
     * @param e exception
     * @return {@link io.adana.infinite.dependencies.exception.BaseResponse}
     */
    @ExceptionHandler(DuplicateKeyException.class)
    public io.adana.infinite.dependencies.exception.BaseResponse<String> handleDuplicateKeyException(DuplicateKeyException e) {
        log.error(e.getMessage(), e);
        return io.adana.infinite.dependencies.exception.BaseResponse.error(ResultCodeEnum.RESULT_EXIST, "数据库中已存在该记录");
    }

    /**
     * deal the situation which display the message of thread exception.
     *
     * @param e exception
     * @return {@link io.adana.infinite.dependencies.exception.BaseResponse}
     */
    @ExceptionHandler(Exception.class)
    public io.adana.infinite.dependencies.exception.BaseResponse<Throwable> handleException(Exception e) {
        log.error(e.getMessage(), e);
        return io.adana.infinite.dependencies.exception.BaseResponse.error(ResultCodeEnum.RESULT_ERROR, e.getCause());
    }

}