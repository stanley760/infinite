package io.adana.infinite.framework.common.exception;

/**
 * @author sakura
 * @date 2022/7/18 10:14
 */
public interface ResultCode {
    /**
     * return to the code of response.
     *
     * @return {@link Integer}
     */
    int getCode();

    /**
     * return the message of response.
     *
     * @return {@link String}
     */
    String getMsg();
}
