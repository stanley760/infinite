package io.adana.infinite.common.web.service;

import io.adana.infinite.common.web.domain.enums.ResultCodeEnum;
import io.adana.infinite.common.web.exception.BaseResponse;

public class ZeroIdGen implements IdGen{
    @Override
    public BaseResponse<Object> get(String key) {
        return new BaseResponse<>(ResultCodeEnum.RESULT_OK, Boolean.TRUE);
    }

    @Override
    public boolean init() {
        return true;
    }
}
