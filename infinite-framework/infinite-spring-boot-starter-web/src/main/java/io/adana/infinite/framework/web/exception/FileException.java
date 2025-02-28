package io.adana.infinite.framework.web.exception;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author ywb
 * @description:
 * @datetime 2025-02-28 11:26
 * @version: 1.0
 */
@Getter
@AllArgsConstructor
public enum FileException implements ResultCode {
    FILE_NOT_EMPTY(ResultCodeEnum.FILE_UPLOAD_NOT_EMPTY.getCode(), "the file is not empty"),

    FILE_UPLOADING_ERROR(ResultCodeEnum.FILE_UPLOAD_ERROR.getCode(), "the file is not exist"),

    ;


    private final int code;

    private final String msg;
}
