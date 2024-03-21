package io.adana.infinite.web.generator;

import com.mybatisflex.core.keygen.IKeyGenerator;
import io.adana.infinite.dependencies.exception.Asserts;
import io.adana.infinite.dependencies.exception.BaseResponse;
import io.adana.infinite.dependencies.utils.Json2ObjectUtil;
import io.adana.infinite.id.api.DistributedIdApi;
import io.adana.infinite.web.domain.constant.WebConstant;
import io.adana.infinite.web.exception.CommonWebException;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * @author sakura
 */
@Component
@RequiredArgsConstructor
public class DefinedIdGenerator implements IKeyGenerator {

    private final DistributedIdApi distributedIdApi;

    @Override
    public Object generate(Object entity, String keyColumn) {
        BaseResponse<String> resp = distributedIdApi.getNextId(WebConstant.ID_KEY);
        String data = Json2ObjectUtil.covert2Object(resp, String.class);
        Asserts.isFalse(StringUtils.isBlank(data)).throwException(CommonWebException.GET_NEXT_ID_ERROR);
        return data;
    }
}
