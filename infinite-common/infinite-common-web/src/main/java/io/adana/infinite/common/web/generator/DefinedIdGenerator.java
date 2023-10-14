package io.adana.infinite.common.web.generator;

import com.baomidou.mybatisplus.core.incrementer.IdentifierGenerator;
import io.adana.infinite.common.dependencies.exception.Asserts;
import io.adana.infinite.common.dependencies.exception.BaseResponse;
import io.adana.infinite.common.dependencies.utils.Json2ObjectUtil;
import io.adana.infinite.common.id.api.DistributedIdApi;
import io.adana.infinite.common.web.exception.CommonWebException;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * @author sakura
 */
@Component
@RequiredArgsConstructor
public class DefinedIdGenerator implements IdentifierGenerator {

    private final DistributedIdApi distributedIdApi;

    @Override
    public Number nextId(Object entity) {
        final String key = "web";
        BaseResponse<String> resp = distributedIdApi.getNextId(key);
        String data = Json2ObjectUtil.covert2Object(resp, String.class);
        Asserts.isFalse(StringUtils.isBlank(data)).throwException(CommonWebException.GET_NEXT_ID_ERROR);
        return Long.parseLong(data);
    }
}
