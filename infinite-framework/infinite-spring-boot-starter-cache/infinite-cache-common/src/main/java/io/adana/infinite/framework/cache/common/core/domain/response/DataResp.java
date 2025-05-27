package io.adana.infinite.framework.cache.common.core.domain.response;

import lombok.Getter;
import lombok.Setter;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-22 10:17
 * @version: 1.0
 */
@Getter
@Setter
public class DataResp {

    private CacheRespCode resultCode;

    private String message;

    private Object data;

    public DataResp(Throwable e) {
        this.resultCode = CacheRespCode.FAIL;
        this.message = "error : " + e.getClass() + ", " + e.getMessage();
    }

    public DataResp(CacheRespCode resultCode, String message, Object data) {
        this.resultCode = resultCode;
        this.message = message;
        this.data = data;
    }

    public Object getData() {
        return CacheGetResp.unwrapValue(data);
    }

    public Object getOriginData() {
        return data;
    }


}
