package io.adana.infinite.system.exception;

import io.adana.infinite.dependencies.domain.consts.CommonBizConstant;
import io.adana.infinite.dependencies.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author sakura
 * @date 2022/11/13 16:02
 */

@Getter
@AllArgsConstructor
public enum UserException implements ResultCode {
    /**
     * nickName is null.
     */
    USER_NICK_NAME_NULL(CommonBizConstant.PARAM_INVALID_CODE, "nick name must not be null."),
    /**
     * userName is null.
     */
    USER_NAME_NULL(CommonBizConstant.PARAM_INVALID_CODE, "username must not be null."),

    /**
     * password is null
     */
    USER_PASSWORD_NULL(CommonBizConstant.PARAM_INVALID_CODE, "password must not be null."),

    /**
     * the parameter which is null about user .
     */
    USER_DATA_NULL(CommonBizConstant.PARAM_INVALID_CODE, "parameters must not be null."),

    /**
     *
     */
    MENU_DATA_NULL(CommonBizConstant.PARAM_INVALID_CODE, "the result must not be null"),


    DEPT_ID_NULL(CommonBizConstant.PARAM_INVALID_CODE, "the department id must not be null."),

    DEPT_IDS_NULL(CommonBizConstant.PARAM_INVALID_CODE, "the dept's id list must not be null."),

    DEPT_NOS_NULL(CommonBizConstant.PARAM_INVALID_CODE, "the dept's no list must not be null.");

    /**
     * code
     */
    private final int code;

    /**
     * message
     */
    private final String msg;
}
