package io.adana.infinite.framework.common.domain.consts;

/**
 * @author sakura
 * @descprition
 * @function CommonBizConstant
 * @date 2022/7/18 08:38
 */
public interface CommonBizConstant {

    /**
     * Parameter's code which express invalid.
     */
    int PARAM_INVALID_CODE = 4000;

    int UNAUTHORIZED_CODE = 4001;

    int REQUEST_METHOD_NOT_ALLOWED_CODE = 9998;

    int REQUEST_REPEAT_CODE = 9999;
    /**
     * the permission is not allowed.
     */
    int RESOURCE_FORBIDDEN_CODE = 4003;
    /**
     * resource can't be found or file.
     */
    int NOT_FOUND_CODE = 4004;
    /**
     * system errors.
     */
    int SERVER_ERROR_CODE = 9000;
    /**
     * success
     */
    int SERVER_SUCCESS_CODE = 0;
    /**
     * operate frequently.
     */
    int OPERATE_FREQUENTLY_CODE = 4441;
    /**
     * repeat result.
     */
    int RESULT_EXIST_CODE = 9990;

}
