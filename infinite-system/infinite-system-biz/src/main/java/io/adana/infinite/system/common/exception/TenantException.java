package io.adana.infinite.system.common.exception;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 租户统一处理异常
 *
 * @author stanley
 * @version 1.0
 * @date 2026-07-23 17:22
 */
@Getter
@AllArgsConstructor
public enum TenantException implements ResultCode {
    TENANT_NOT_EXISTS(ResultCodeEnum.RESULT_NOT_FOUND, "the tenant is not found."),

    TENANT_DISABLE(ResultCodeEnum.REQUEST_PARAM_ERROR, "名字为【{0}】的租户已被禁用"),
    TENANT_EXPIRE(ResultCodeEnum.REQUEST_PARAM_ERROR, "名字为【{0}】的租户已过期"),
    TENANT_USER_COUNT_MAX(ResultCodeEnum.REQUEST_PARAM_ERROR, "租户账号数量已达上限：{0}"),
    ;

    private final int code;

    private final String msg;

    TenantException(ResultCodeEnum resultCode, String msg) {
        this.code = resultCode.getCode();
        this.msg = msg != null && !msg.trim().isEmpty() ? msg : resultCode.getMsg();
    }
}
