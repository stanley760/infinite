package io.adana.infinite.framework.id.service;

import io.adana.infinite.framework.common.exception.BaseResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author stanley
 * @version v1.0
 * @description identity generator with segment.
 * @date 2025/04/18 00:18
 **/
@Slf4j
@Service("SegementService")
public class SegmentService implements IdGenerator {


    @Override
    public BaseResponse<String> getNextId(String prefix, String key) {
        return null;
    }

    @Override
    public BaseResponse<List<String>> getNextId(String prefix, String key, int count) {
        return null;
    }
}
