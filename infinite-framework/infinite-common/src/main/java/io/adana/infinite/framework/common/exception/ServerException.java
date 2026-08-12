package io.adana.infinite.framework.common.exception;

import io.adana.infinite.framework.common.domain.consts.CommonBizConstant;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.text.MessageFormat;

/**
 * @author Lenovo
 * @date 2020/7/22 16:38
 * @description
 */
@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
public class ServerException extends RuntimeException {
    private String msg = "server errors,try again please";
    private int code = CommonBizConstant.SERVER_ERROR_CODE;

    public ServerException() {
        super();
    }

    public ServerException(String msg) {
        super(msg);
        this.msg = msg;
    }

    public ServerException(int code, Throwable e) {
        super(e);
        this.code = code;
    }

    public ServerException(String msg, Throwable e) {
        super(msg, e);
        this.msg = msg;
    }

    public ServerException(String msg, int code) {
        super(msg);
        this.msg = msg;
        this.code = code;
    }

    public ServerException(String msg, int code, Throwable e) {
        super(msg, e);
        this.msg = msg;
        this.code = code;
    }

    public ServerException(ResultCode rc, Object... args) {
        super(MessageFormat.format(rc.getMsg(), args));
        this.msg = super.getMessage();
        this.code = rc.getCode();
    }

}
