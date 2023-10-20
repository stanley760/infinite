package io.adana.infinite.common.dependencies.domain.consts;

/**
 * @author sakura
 * @descprition
 * @function CommonBzConstant
 * @date 2022/7/18 08:38
 */
public final class CommonBzConstant {

    /**
     * Parameter's code which express invalid.
     */
    public static final int PARAM_INVALID_CODE = 4000;

    /**
     * the permission is not allowed.
     */
    public static int RESOURCE_FORBIDDEN_CODE = 4003;

    /**
     * resource can't be found or file.
     */
    public static int NOT_FOUND_CODE = 4004;

    /**
     * system errors.
     */
    public static int SERVER_ERROR_CODE = 9000;

    /**
     * success
     */
    public static int SERVER_SUCCESS_CODE = 0;

    /**
     * operate frequently.
     */
    public static int OPERATE_FREQUENTLY_CODE = 4441;

    /**
     * repeat result.
     */
    public static int RESULT_EXIST_CODE = 9990;

    public static final int REQUEST_REPEAT_CODE = 9999;

    private CommonBzConstant() {
        // nothing to do
    }
}
