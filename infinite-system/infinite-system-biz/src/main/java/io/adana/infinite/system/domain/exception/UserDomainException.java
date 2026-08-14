package io.adana.infinite.system.domain.exception;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author sakura
 * @date 2022/11/13 16:02
 */
@Getter
@AllArgsConstructor
public enum UserDomainException implements ResultCode {
    /** nickName is null. */
    USER_NICK_NAME_NULL(ResultCodeEnum.REQUEST_PARAM_ERROR, "nick name must not be null."),
    /** userName is null. */
    USER_NAME_NULL(ResultCodeEnum.REQUEST_PARAM_ERROR, "username must not be null."),

    /** password is null */
    USER_PASSWORD_NULL(ResultCodeEnum.REQUEST_PARAM_ERROR, "password must not be null."),

    USER_OLD_PASSWORD_ERROR(ResultCodeEnum.REQUEST_PARAM_ERROR, "Old password is incorrect."),

    /** the parameter which is null about user . */
    USER_DATA_NULL(ResultCodeEnum.REQUEST_PARAM_ERROR, "parameters must not be null."),

    USER_NAME_SAME_ERROR(ResultCodeEnum.REQUEST_PARAM_ERROR, "Username already exists: {0}"),

    /** 手机号已存在 */
    USER_MOBILE_EXISTS(ResultCodeEnum.REQUEST_PARAM_ERROR, "Mobile already exists: {0}"),

    /** 邮箱已存在 */
    USER_EMAIL_EXISTS(ResultCodeEnum.REQUEST_PARAM_ERROR, "Email already exists: {0}"),

    /** 部门不存在或未启用 */
    DEPT_NOT_FOUND_OR_DISABLED(
            ResultCodeEnum.REQUEST_PARAM_ERROR, "Department not found or disabled: {0}"),

    /** 岗位不存在或未启用 */
    POST_NOT_FOUND_OR_DISABLED(
            ResultCodeEnum.REQUEST_PARAM_ERROR, "Post not found or disabled: {0}"),

    USER_STATUS_DISABLED_ERROR(ResultCodeEnum.REQUEST_PARAM_ERROR, "User is disabled"),

    USER_STATUS_LOCK_ERROR(ResultCodeEnum.REQUEST_PARAM_ERROR, "User is locked"),

    USER_OPERATE_STATUS_ERROR(
            ResultCodeEnum.REQUEST_PARAM_ERROR, "User is not {0}, can not to operate"),

    USER_NOT_FOUND_ERROR(ResultCodeEnum.RESULT_NOT_FOUND, "the user {0} is not found."),
    /** */
    MENU_DATA_NULL(ResultCodeEnum.REQUEST_PARAM_ERROR, "the result must not be null"),

    DEPT_ID_NULL(ResultCodeEnum.REQUEST_PARAM_ERROR, "the department id must not be null."),

    DEPT_IDS_NULL(ResultCodeEnum.REQUEST_PARAM_ERROR, "the dept's id list must not be null."),

    DEPT_NOS_NULL(ResultCodeEnum.REQUEST_PARAM_ERROR, "the dept's no list must not be null.");

    /** code */
    private final int code;

    /** message */
    private final String msg;

    UserDomainException(ResultCodeEnum resultCode, String msg) {
        this.code = resultCode.getCode();
        this.msg = msg != null && !msg.trim().isEmpty() ? msg : resultCode.getMsg();
    }
}
