package io.adana.infinite.framework.common.exception;

import io.adana.infinite.framework.common.function.ThrowExceptionFunction;
import java.text.MessageFormat;

/**
 * the function of which get some exception to front end.
 *
 * @author sakurayang
 * @date 2022/01/15 22:56
 */
public final class Asserts {

    private Asserts() {
        // Empty
    }

    /**
     * throw exception thought get the value of expression that result is true.
     *
     * @param expression the parameter
     */
    public static void success(Boolean expression) {
        if (Boolean.FALSE.equals(expression)) {
            throw new ServerException();
        }
    }

    /**
     * the funtion is same with success{@link public static void success(Boolean expression,
     * ResultCode resultCode)} For example: Asserts.isTrue(expression).throwException(resultCode);
     *
     * @param expression boolean expression
     * @return {@link ThrowExceptionFunction}
     */
    public static ThrowExceptionFunction isTrue(Boolean expression) {
        return resultCode -> success(expression, resultCode);
    }

    public static ThrowExceptionFunction isTrue(Boolean expression, Object... params) {
        return resultCode -> success(expression, resultCode, params);
    }

    /**
     * throw exception thought values of combining the expression and resultCode that result is
     * true.
     *
     * @param expression the parameter
     * @param resultCode the code
     */
    public static void success(Boolean expression, ResultCode resultCode) {
        if (Boolean.FALSE.equals(expression)) {
            throw new ServerException(resultCode.getMsg(), resultCode.getCode());
        }
    }

    /**
     * throw exception thought some parameters that result is true.
     *
     * @param expression the Boolean expression.
     * @param code the code of response.
     * @param msg the message of response.
     */
    public static void success(Boolean expression, Integer code, String msg) {
        if (Boolean.FALSE.equals(expression)) {
            throw new ServerException(msg, code);
        }
    }

    public static void success(Boolean expression, ResultCode resultCode, Object... args) {
        if (Boolean.FALSE.equals(expression)) {
            throw new ServerException(
                    MessageFormat.format(resultCode.getMsg(), args), resultCode.getCode());
        }
    }

    /**
     * throw exception if the result of expression is false
     *
     * @param expression the boolean expression.
     * @throws ServerException {@link ServerException}
     */
    public static void error(Boolean expression) throws ServerException {
        if (Boolean.TRUE.equals(expression)) {
            throw new ServerException();
        }
    }

    /**
     * the funtion is same with error{@link public static void success(Boolean expression,
     * ResultCode resultCode)} For example: Asserts.isFalse(expression).throwException(resultCode);
     *
     * @param expression boolean expression
     * @return {@link ThrowExceptionFunction}
     */
    public static ThrowExceptionFunction isFalse(Boolean expression) {
        return resultCode -> error(expression, resultCode);
    }

    public static ThrowExceptionFunction isFalse(Boolean expression, Object... params) {
        return resultCode -> error(expression, resultCode, params);
    }

    /**
     * throw exception if the result of expression is false
     *
     * @param expression the result of bool.
     * @param resultCode the interface.
     */
    public static void error(Boolean expression, ResultCode resultCode) {
        if (Boolean.TRUE.equals(expression)) {
            throw new ServerException(resultCode.getMsg(), resultCode.getCode());
        }
    }

    public static void error(Boolean expression, ResultCode resultCode, Object... args) {
        if (Boolean.TRUE.equals(expression)) {
            throw new ServerException(
                    MessageFormat.format(resultCode.getMsg(), args), resultCode.getCode());
        }
    }

    /**
     * throw exception if the result of expression is false
     *
     * @param expression the expression of the result is bool.
     * @param code the code.
     * @param msg the msg must not be null.
     */
    public static void error(Boolean expression, Integer code, String msg) {
        if (Boolean.TRUE.equals(expression)) {
            throw new ServerException(msg, code);
        }
    }
}
