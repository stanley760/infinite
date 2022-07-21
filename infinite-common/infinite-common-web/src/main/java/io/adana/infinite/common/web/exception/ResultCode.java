package io.adana.infinite.common.web.exception;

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
     * @return {@link java.lang.Integer}
     */
    public int getCode();

    /**
     * return the message of response.
     *
     * @return {@link java.lang.String}
     */
    public String getMsg();
}
