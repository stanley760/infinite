package io.adana.infinite.system.common.exception;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author stanley
 */
@Getter
@AllArgsConstructor
public enum DeptException implements ResultCode {
    PARENT_ID_NOT_EXISTED(ResultCodeEnum.RESULT_NOT_FOUND, "父部门已停用"),
    CURRENT_DEPT_NOT_EXISTED(ResultCodeEnum.RESULT_NOT_FOUND, "当前部门不存在"),
    DEPT_PARENT_ERROR(ResultCodeEnum.REQUEST_PARAM_ERROR, "不能设置自己为父部门"),
    DEPT_PARENT_IS_CHILD(ResultCodeEnum.REQUEST_PARAM_ERROR, "不能设置自己的子部门为父部门"),
    DEPT_NAME_DUPLICATE(ResultCodeEnum.REQUEST_PARAM_ERROR, "已经存在该名字的部门"),
    ;
    private final int code;

    private final String msg;

    DeptException(ResultCodeEnum resultCode, String msg) {
        this.code = resultCode.getCode();
        this.msg = msg != null && !msg.trim().isEmpty() ? msg : resultCode.getMsg();
    }
}
