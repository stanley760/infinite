package io.adana.infinite.common.web.exception;

import io.adana.infinite.common.dependencies.domain.enums.ResultCodeEnum;
import io.adana.infinite.common.dependencies.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author sakura
 */

@Getter
@AllArgsConstructor
public enum CommonWebException implements ResultCode {

    /**
     * get the data must not be empty.
     */
    GET_NEXT_ID_ERROR(ResultCodeEnum.RESULT_ERROR.getCode(), "the id must not be empty by calling the interface of which named getNextId."),

    /**
     * the bean name must not be empty.
     */
    GET_BEAN_NAME_ERROR(ResultCodeEnum.RESULT_ERROR.getCode(), "the bean name must not be empty.");

    private final int code;

    private final String msg;
}
