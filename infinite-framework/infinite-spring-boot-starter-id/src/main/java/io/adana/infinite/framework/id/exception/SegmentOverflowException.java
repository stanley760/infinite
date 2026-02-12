package io.adana.infinite.framework.id.exception;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;

/**
 * Segment overflow exception - thrown when segment capacity is exceeded
 *
 * @author stanley
 * @version v1.0
 * @description segment overflow exception
 * @date 2025/04/18 00:10
 */
public class SegmentOverflowException extends RuntimeException {

    private final int code;
    private final String message;

    public SegmentOverflowException(String message) {
        super(message);
        this.code = ResultCodeEnum.RESULT_ERROR.getCode();
        this.message = message;
    }

    public SegmentOverflowException(int code, String message) {
        super(message);
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }
}
