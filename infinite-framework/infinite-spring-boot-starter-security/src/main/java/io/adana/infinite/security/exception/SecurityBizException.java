package io.adana.infinite.security.exception;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * security exception class
 *
 * @author stanley
 * @date 2023/11/05 21:31
 * @version v1.0
 */
@Getter
@AllArgsConstructor
public enum SecurityBizException implements ResultCode {

    /** 用户登陆/权限控制 --- 该用户不存在 */
    USER_INFO_NOT_NULL(ResultCodeEnum.REQUEST_PARAM_ERROR, "该用户不存在"),

    /** token验证 --- 无效token数据 */
    TOKEN_ILLEGAL_IS_ERROR(ResultCodeEnum.REQUEST_PARAM_ERROR, "无效token"),
    ;

    private final int code;

    private final String msg;

    SecurityBizException(ResultCodeEnum resultCode, String msg) {
        this.code = resultCode.getCode();
        this.msg = msg != null && !msg.trim().isEmpty() ? msg : resultCode.getMsg();
    }
}
