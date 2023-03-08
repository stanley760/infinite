package io.adana.infinite.common.dependencies.exception;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.adana.infinite.common.dependencies.domain.enums.ResultCodeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

import java.io.Serializable;

/**
 * @author sakura
 * @description <p>
 * 统一返回前端数据格式类
 * </p>
 */
@ApiModel(value = "返回实体对象")
@JsonPropertyOrder({"code", "msg", "data"})
public class BaseResponse<T> implements Serializable {

    private static final long serialVersionUID = 7366241457219331690L;

    @ApiModelProperty(value = "返回代码")
    private int code;

    @ApiModelProperty(value = "返回消息内容")
    private String msg;

    @ApiModelProperty(value = "返回数据内容")
    private T data;

    public BaseResponse() {
    }

    public BaseResponse(ResultCodeEnum rc, T data) {
        this.msg = rc.getMsg();
        this.code = rc.getCode();
        this.data = data;
    }

    public BaseResponse(int code, String msg, T data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    /**
     * callback the method of which represents the status on success(no data)
     *
     * @return Base_Response
     */
    public static <T> BaseResponse<T> success() {
        return success(ResultCodeEnum.RESULT_OK.getMsg(), null);
    }

    /**
     *
     * @param msg  message
     * @param data the data
     * @return any Type
     */
    public static <T> BaseResponse<T> success(String msg, T data) {
        return success(ResultCodeEnum.RESULT_OK.getCode(), msg, data);
    }
    /**
     * callback the method which is success and transmit data
     *
     * @param data data
     * @return Base_Response
     */
    public static <T> BaseResponse<T> success(T data) {
        return success(ResultCodeEnum.RESULT_OK.getMsg(), data);
    }

    /**
     *
     * @param rc the enum class of result.
     * @param data back the data
     * @param <T> all types
     * @return any type which function back the result.
     */
    public static <T> BaseResponse<T> success(ResultCodeEnum rc, T data) {
        return new BaseResponse<>(rc, data);
    }

    public static <T> BaseResponse<T> success(int code, String msg, T data) {
        return new BaseResponse<>(code, msg, data);
    }

    public static <T> BaseResponse<T> error() {
        return error(ResultCodeEnum.RESULT_ERROR);
    }
    /**
     * callback the fail with transmitting the enum Object named resultCode.
     *
     * @param rc the enum Object
     * @return Base_Response
     */
    public static <T> BaseResponse<T> error(ResultCodeEnum rc) {
        return error(rc.getCode(), rc.getMsg(), null);
    }

    public static <T> BaseResponse<T> error(String msg, T data) {
        return error(ResultCodeEnum.RESULT_ERROR.getCode(), msg, data);
    }
    /**
     * the function of return
     *
     * @param data the data
     * @return any type
     */
    public static <T> BaseResponse<T> error(T data) {
        return error(ResultCodeEnum.RESULT_ERROR.getMsg(), data);
    }

    /**
     * callback the fail which transmitting the enum Object named resultCode and data.
     *
     * @param rc the enum Object
     * @param data   data
     * @return Base_Response
     */
    public static <T> BaseResponse<T> error(ResultCodeEnum rc, T data) {
        return new BaseResponse<>(rc.getCode(), rc.getMsg(), data);
    }

    /**
     *
     *
     * @param code  the code must be not null.
     * @param msg   the msg must be not null.
     * @param data  the data must be not null.
     * @param <T>   the generic type.
     * @return  {@link BaseResponse}
     */
    public static <T> BaseResponse<T> error(int code, String msg, T data) {
        return new BaseResponse<>(code, msg, data);
    }

    /**
     * return the data with the programming of a chain.
     *
     * @param data  the data in context.
     * @return  {@link BaseResponse}
     */
    public BaseResponse<T> data(T data) {
        this.setData(data);
        return this;
    }


    /**
     * set the value of message.
     *
     * @param message the message of an exception
     * @return {@link BaseResponse}
     */
    public BaseResponse<T> msg(String message) {
        this.setMsg(message);
        return this;
    }

    /**
     * set the code of an exception.
     *
     * @param code  the code of an exception.
     * @return  {@link BaseResponse}
     */
    public BaseResponse<T> code(int code) {
        this.setCode(code);
        return this;
    }
}
