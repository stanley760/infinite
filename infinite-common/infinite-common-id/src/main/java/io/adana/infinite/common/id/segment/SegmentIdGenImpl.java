package io.adana.infinite.common.id.segment;

import io.adana.infinite.common.id.IdGenerator;
import io.adana.infinite.common.web.exception.BaseResponse;

import java.util.List;

/**
 * @author sakura
 * @description: segment相关业务生成id逻辑
 * @datetime 2023-01-03 14:24
 * @version: 1.0
 */
public class SegmentIdGenImpl implements IdGenerator {


    @Override
    public BaseResponse<String> getNextId(String key) {
        return null;
    }

    @Override
    public BaseResponse<List<String>> getNextId(String key, Long count) {
        return null;
    }
}
