package io.adana.infinite.common.dependencies.exception;

/**
 * @author sakura
 * @descprition
 * @function ResultCode
 * @date 2022/7/18 10:14
 */
public interface ResultCode {
    /**
     * return to the code of response.
     *
     * @return {@link Integer}
     */
    public int getCode();

    /**
     * return the message of response.
     *
     * @return {@link String}
     */
    public String getMsg();
}
