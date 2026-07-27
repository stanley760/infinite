package io.adana.infinite.framework.common.exception;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;

/**
 * @author sakura
 *     <p>统一返回前端数据格式类
 */
@Setter
@Getter
@Schema(description = "返回实体对象")
@JsonPropertyOrder({"code", "msg", "data"})
public class BaseResponse<T> implements Serializable {

    @Serial private static final long serialVersionUID = 7366241457219331690L;

    @Schema(description = "返回代码")
    private int code;

    @Schema(description = "返回消息内容")
    private String msg;

    @Schema(description = "返回数据内容")
    private T data;

    public BaseResponse() {}

    public BaseResponse(ResultCodeEnum rc, T data) {
        this.msg = rc.getMsg();
        this.code = rc.getCode();
        this.data = data;
    }

    public BaseResponse(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public BaseResponse(int code, String msg, T data) {
        this.code = code;
        this.msg = msg;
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
     * @param msg message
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
        return error(ResultCodeEnum.SYSTEM_ERROR);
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

    public static <T> BaseResponse<T> error(String msg) {
        return error(ResultCodeEnum.SYSTEM_ERROR.getCode(), msg, null);
    }

    public static <T> BaseResponse<T> error(String msg, T data) {
        return error(ResultCodeEnum.SYSTEM_ERROR.getCode(), msg, data);
    }

    /**
     * the function of return
     *
     * @param data the data
     * @return any type
     */
    public static <T> BaseResponse<T> error(T data) {
        return error(ResultCodeEnum.SYSTEM_ERROR.getMsg(), data);
    }

    /**
     * callback the fail which transmitting the enum Object named resultCode and data.
     *
     * @param rc the enum Object
     * @param data data
     * @return Base_Response
     */
    public static <T> BaseResponse<T> error(ResultCodeEnum rc, T data) {
        return new BaseResponse<>(rc.getCode(), rc.getMsg(), data);
    }

    public static <T> BaseResponse<T> error(int code, String msg) {
        return new BaseResponse<>(code, msg);
    }

    /**
     * @param code the code must be not null.
     * @param msg the msg must be not null.
     * @param data the data must be not null.
     * @param <T> the generic type.
     * @return {@link BaseResponse}
     */
    public static <T> BaseResponse<T> error(int code, String msg, T data) {
        return new BaseResponse<>(code, msg, data);
    }

    public static boolean isSuccess(Integer code) {
        return Objects.equals(code, ResultCodeEnum.RESULT_OK.getCode());
    }

    @JsonIgnore
    public boolean isSuccess() {
        return isSuccess(code);
    }

    @JsonIgnore
    public boolean isError() {
        return !isSuccess(code);
    }

    public void checkError() throws ServerException {
        if (isSuccess()) {
            return;
        }
        throw new ServerException(msg, code);
    }

    /**
     * return the data with the programming of a chain.
     *
     * @param data the data in context.
     * @return {@link BaseResponse}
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
     * @param code the code of an exception.
     * @return {@link BaseResponse}
     */
    public BaseResponse<T> code(int code) {
        this.setCode(code);
        return this;
    }

    // ========= Boolean 操作结果映射 =========

    /**
     * 将 Boolean 操作结果映射为 BaseResponse
     *
     * <p>{@code true} → {@link #success}，{@code false} → {@link #error(String)}
     *
     * @param result 操作结果
     * @param errorMsg 操作失败时的错误消息
     * @return 操作结果响应
     */
    public static BaseResponse<Boolean> of(Boolean result, String errorMsg) {
        return Boolean.TRUE.equals(result) ? success(result) : error(errorMsg);
    }

    // ========= 和 Exception 异常体系集成 =========

    /** 判断是否有异常。如果有，则抛出 {@link ServerException} 异常 如果没有，则返回 {@link #data} 数据 */
    @JsonIgnore // 避免 jackson 序列化
    public T getCheckedData() {
        checkError();
        return data;
    }
}
