package io.adana.infinite.framework.id.service;

import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.id.api.DistributedIdApi;
import io.adana.infinite.framework.id.exception.DistributedIdException;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

/**
 * 批量生成id以及id缓存实现
 *
 * @author sakura
 */
@Slf4j
public class SnowflakeService implements DistributedIdApi {

    private final IdGenerator idGen;

    public SnowflakeService(IdGenerator idGen) {
        this.idGen = idGen;
    }

    @Override
    public BaseResponse<String> getNextId(String key) {
        return getNextId(null, key);
    }

    @Override
    public BaseResponse<List<String>> getNextId(String key, int count) {
        return getNextId(null, key, count);
    }

    @Override
    public BaseResponse<String> getNextId(String prefix, String key) {
        checkSnowflakeMode(key);
        return idGen.getNextId(prefix, key);
    }

    @Override
    public BaseResponse<List<String>> getNextId(String prefix, String key, int count) {
        checkSnowflakeMode(key);
        return idGen.getNextId(prefix, key, count);
    }

    /**
     * check the configuration of snowflake is valid or not.
     *
     * @param key the business's tag.
     */
    private void checkSnowflakeMode(String key) {
        Asserts.isTrue(StringUtils.isNotBlank(key))
                .throwException(DistributedIdException.KEY_NOT_BE_EMPTY);
    }
}
